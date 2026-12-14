package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.AdminResetResult;
import mk.ukim.finki.autocare.model.dto.RecoveryQuestionsDto;
import mk.ukim.finki.autocare.model.dto.RecoveryQuestionsResponse;
import mk.ukim.finki.autocare.model.dto.RecoveryResetDto;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.model.exceptions.RecoveryAskAdminException;
import mk.ukim.finki.autocare.model.exceptions.RecoveryLockedException;
import mk.ukim.finki.autocare.model.exceptions.RecoveryNotSetUpException;
import mk.ukim.finki.autocare.model.exceptions.WrongSecurityAnswersException;
import mk.ukim.finki.autocare.model.validation.UsernameRules;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.service.PasswordRecoveryService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

@Service
public class PasswordRecoveryServiceImpl implements PasswordRecoveryService {

    static final int MAX_ATTEMPTS = 5;
    static final Duration LOCK_TIME = Duration.ofMinutes(15);

    private static final DateTimeFormatter SHOP_TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public PasswordRecoveryServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public RecoveryQuestionsResponse findQuestions(RecoveryQuestionsDto dto) {
        User admin = findAdminForRecovery(dto.username());
        return new RecoveryQuestionsResponse(admin.getSecurityQuestion1().getText(),
                admin.getSecurityQuestion2().getText());
    }

    /** A wrong attempt is counted, and a lock saved, even though the request ends in an error. */
    @Override
    @Transactional(noRollbackFor = {WrongSecurityAnswersException.class, RecoveryLockedException.class})
    public void reset(RecoveryResetDto dto) {
        User admin = findAdminForRecovery(dto.username());
        if (admin.getRecoveryLockedUntil() != null) {
            // An earlier lock has run out: counting starts again.
            admin.clearRecoveryLock();
        }

        boolean firstRight = SecurityAnswers.matches(this.passwordEncoder, dto.answer1(), admin.getSecurityAnswer1Hash());
        boolean secondRight = SecurityAnswers.matches(this.passwordEncoder, dto.answer2(), admin.getSecurityAnswer2Hash());
        if (!firstRight || !secondRight) {
            countWrongAttempt(admin);
        }

        admin.setPassword(this.passwordEncoder.encode(dto.newPassword()));
        admin.clearRecoveryLock();
    }

    @Override
    @Transactional
    public AdminResetResult resetAdmin() {
        User admin = this.userRepository.findFirstByRole(Role.ROLE_ADMIN)
                .orElseThrow(() -> new IllegalStateException("There is no admin account to reset"));
        String temporaryPassword = TemporaryPasswords.generate();
        admin.setPassword(this.passwordEncoder.encode(temporaryPassword));
        admin.clearRecoveryLock();
        admin.clearSecurityQuestions();
        return new AdminResetResult(admin.getUsername(), temporaryPassword);
    }

    private void countWrongAttempt(User admin) {
        int attempts = admin.getFailedRecoveryAttempts() + 1;
        if (attempts >= MAX_ATTEMPTS) {
            Instant lockedUntil = this.clock.instant().plus(LOCK_TIME);
            admin.setFailedRecoveryAttempts(0);
            admin.setRecoveryLockedUntil(lockedUntil);
            throw locked(lockedUntil);
        }
        admin.setFailedRecoveryAttempts(attempts);
        throw new WrongSecurityAnswersException(MAX_ATTEMPTS - attempts);
    }

    /** The admin's account, if this is the admin's username, recovery isn't locked and the questions are set. */
    private User findAdminForRecovery(String username) {
        User admin = this.userRepository.findByUsername(UsernameRules.normalize(username))
                .filter(User::isAdmin)
                .orElseThrow(RecoveryAskAdminException::new);
        if (admin.isRecoveryLockedAt(this.clock.instant())) {
            throw locked(admin.getRecoveryLockedUntil());
        }
        if (!admin.hasSecurityQuestions()) {
            throw new RecoveryNotSetUpException();
        }
        return admin;
    }

    private RecoveryLockedException locked(Instant lockedUntil) {
        return new RecoveryLockedException(lockedUntil, SHOP_TIME.format(lockedUntil.atZone(this.clock.getZone())));
    }
}
