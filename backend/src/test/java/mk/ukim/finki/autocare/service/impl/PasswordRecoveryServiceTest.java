package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.SecurityQuestion;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.AdminResetResult;
import mk.ukim.finki.autocare.model.dto.RecoveryQuestionsDto;
import mk.ukim.finki.autocare.model.dto.RecoveryResetDto;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.model.exceptions.RecoveryAskAdminException;
import mk.ukim.finki.autocare.model.exceptions.RecoveryLockedException;
import mk.ukim.finki.autocare.model.exceptions.RecoveryNotSetUpException;
import mk.ukim.finki.autocare.model.exceptions.WrongSecurityAnswersException;
import mk.ukim.finki.autocare.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Admin password recovery: both answers must be right; after 5 wrong attempts it is locked for 15 minutes.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PasswordRecoveryServiceTest {

    private static final ZoneId SKOPJE = ZoneId.of("Europe/Skopje");

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-14T13:00:00Z"), SKOPJE);

    private PasswordRecoveryServiceImpl service;
    private User admin;
    private User mechanic;

    @BeforeEach
    void setUp() {
        this.service = new PasswordRecoveryServiceImpl(this.userRepository, this.passwordEncoder, this.clock);

        this.admin = new User("admin", this.passwordEncoder.encode("admin1234"), "Никола Трајковски", Role.ROLE_ADMIN);
        this.admin.setSecurityQuestions(
                new SecurityQuestion("Како се викаше вашето прво милениче?"),
                SecurityAnswers.hash(this.passwordEncoder, "Рекс"),
                new SecurityQuestion("Во кој град сте родени?"),
                SecurityAnswers.hash(this.passwordEncoder, "Скопје"));
        this.mechanic = new User("marko", this.passwordEncoder.encode("marko1234"), "Марко Петровски",
                Role.ROLE_MECHANIC);

        when(this.userRepository.findByUsername("admin")).thenReturn(Optional.of(this.admin));
        when(this.userRepository.findByUsername("marko")).thenReturn(Optional.of(this.mechanic));
        when(this.userRepository.findByUsername("admn")).thenReturn(Optional.empty());
        when(this.userRepository.findFirstByRole(Role.ROLE_ADMIN)).thenReturn(Optional.of(this.admin));
    }

    @Test
    void questions_ofTheAdmin_areShown() {
        assertThat(this.service.findQuestions(new RecoveryQuestionsDto("Admin")))
                .satisfies(questions -> {
                    assertThat(questions.question1()).isEqualTo("Како се викаше вашето прво милениче?");
                    assertThat(questions.question2()).isEqualTo("Во кој град сте родени?");
                });
    }

    @Test
    void aMechanicsUsername_andAnUnknownOne_getTheSameAskTheAdminAnswer() {
        assertThatThrownBy(() -> this.service.findQuestions(new RecoveryQuestionsDto("marko")))
                .isInstanceOf(RecoveryAskAdminException.class);
        assertThatThrownBy(() -> this.service.findQuestions(new RecoveryQuestionsDto("admn")))
                .isInstanceOf(RecoveryAskAdminException.class)
                .hasMessage(new RecoveryAskAdminException().getMessage());
        assertThatThrownBy(() -> this.service.reset(reset("marko", "Рекс", "Скопје")))
                .isInstanceOf(RecoveryAskAdminException.class);
    }

    @Test
    void correctAnswers_setTheNewPassword() {
        this.service.reset(reset("admin", "Рекс", "Скопје"));

        assertThat(this.passwordEncoder.matches("novaLozinka9", this.admin.getPassword())).isTrue();
    }

    @Test
    void answers_ignoreUpperAndLowerCase_andExtraSpaces() {
        this.service.reset(reset("admin", "  рЕКС ", "СКОПЈЕ  "));

        assertThat(this.passwordEncoder.matches("novaLozinka9", this.admin.getPassword())).isTrue();
    }

    @Test
    void oneWrongAnswer_isRefused_andCounted() {
        assertThatThrownBy(() -> this.service.reset(reset("admin", "Рекс", "Битола")))
                .isInstanceOf(WrongSecurityAnswersException.class)
                .hasMessage("Одговорите не се точни. Преостануваат уште 4 обиди.");

        assertThat(this.admin.getFailedRecoveryAttempts()).isEqualTo(1);
        assertThat(this.passwordEncoder.matches("admin1234", this.admin.getPassword())).isTrue();
    }

    @Test
    void fiveWrongAttempts_lockRecoveryFor15Minutes_evenForCorrectAnswers() {
        for (int attempt = 1; attempt <= 4; attempt++) {
            assertThatThrownBy(() -> this.service.reset(reset("admin", "погрешно", "погрешно")))
                    .isInstanceOf(WrongSecurityAnswersException.class);
        }
        assertThatThrownBy(() -> this.service.reset(reset("admin", "погрешно", "погрешно")))
                .isInstanceOf(RecoveryLockedException.class)
                .hasMessage("Премногу погрешни обиди. Обновувањето на лозинката е заклучено до 14:15.");
        assertThat(this.admin.getRecoveryLockedUntil()).isEqualTo(Instant.parse("2026-12-14T13:15:00Z"));

        this.clock.advance(Duration.ofMinutes(14));
        assertThatThrownBy(() -> this.service.reset(reset("admin", "Рекс", "Скопје")))
                .isInstanceOf(RecoveryLockedException.class);
        assertThatThrownBy(() -> this.service.findQuestions(new RecoveryQuestionsDto("admin")))
                .isInstanceOf(RecoveryLockedException.class);
        assertThat(this.passwordEncoder.matches("admin1234", this.admin.getPassword())).isTrue();
    }

    @Test
    void afterTheLockEnds_correctAnswersWorkAgain() {
        lockRecovery();

        this.clock.advance(Duration.ofMinutes(15));
        this.service.reset(reset("admin", "Рекс", "Скопје"));

        assertThat(this.passwordEncoder.matches("novaLozinka9", this.admin.getPassword())).isTrue();
        assertThat(this.admin.getRecoveryLockedUntil()).isNull();
        assertThat(this.admin.getFailedRecoveryAttempts()).isZero();
    }

    @Test
    void afterTheLockEnds_theCountStartsAgain() {
        lockRecovery();
        this.clock.advance(Duration.ofMinutes(16));

        assertThatThrownBy(() -> this.service.reset(reset("admin", "погрешно", "погрешно")))
                .isInstanceOf(WrongSecurityAnswersException.class)
                .hasMessage("Одговорите не се точни. Преостануваат уште 4 обиди.");
    }

    @Test
    void aSuccess_clearsEarlierWrongAttempts() {
        assertThatThrownBy(() -> this.service.reset(reset("admin", "погрешно", "Скопје")))
                .isInstanceOf(WrongSecurityAnswersException.class);

        this.service.reset(reset("admin", "Рекс", "Скопје"));

        assertThat(this.admin.getFailedRecoveryAttempts()).isZero();
    }

    @Test
    void theLastAttemptLeft_isSaidInTheSingular() {
        this.admin.setFailedRecoveryAttempts(3);

        assertThatThrownBy(() -> this.service.reset(reset("admin", "погрешно", "погрешно")))
                .hasMessage("Одговорите не се точни. Преостанува уште 1 обид.");
    }

    @Test
    void anAdminWithoutQuestions_cantRecover() {
        this.admin.clearSecurityQuestions();

        assertThatThrownBy(() -> this.service.findQuestions(new RecoveryQuestionsDto("admin")))
                .isInstanceOf(RecoveryNotSetUpException.class);
    }

    @Test
    void theResetCommand_setsATemporaryPassword_unlocksRecovery_andRemovesTheQuestions() {
        lockRecovery();

        AdminResetResult result = this.service.resetAdmin();

        assertThat(result.username()).isEqualTo("admin");
        assertThat(result.temporaryPassword()).hasSize(12);
        assertThat(mk.ukim.finki.autocare.model.validation.PasswordRules.isValid(result.temporaryPassword())).isTrue();
        assertThat(this.passwordEncoder.matches(result.temporaryPassword(), this.admin.getPassword())).isTrue();
        assertThat(this.admin.isRecoveryLockedAt(this.clock.instant())).isFalse();
        assertThat(this.admin.getFailedRecoveryAttempts()).isZero();
        assertThat(this.admin.hasSecurityQuestions()).isFalse();
        assertThat(this.admin.getSecurityAnswer1Hash()).isNull();
    }

    private void lockRecovery() {
        for (int attempt = 1; attempt <= 5; attempt++) {
            try {
                this.service.reset(reset("admin", "погрешно", "погрешно"));
            } catch (WrongSecurityAnswersException | RecoveryLockedException expected) {
                // counted
            }
        }
        assertThat(this.admin.isRecoveryLockedAt(this.clock.instant())).isTrue();
    }

    private static RecoveryResetDto reset(String username, String answer1, String answer2) {
        return new RecoveryResetDto(username, answer1, answer2, "novaLozinka9");
    }
}
