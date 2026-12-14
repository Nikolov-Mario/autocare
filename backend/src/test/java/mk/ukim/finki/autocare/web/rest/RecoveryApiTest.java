package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * "Forgot password?" through the API, without a login. The lock's timing is tested in PasswordRecoveryServiceTest.
 */
class RecoveryApiTest extends ApiTestSupport {

    private static final String ASK_ADMIN = "RECOVERY_ASK_ADMIN";

    @BeforeEach
    void adminWithKnownQuestions() throws Exception {
        chooseAdminQuestions(loginAndGetSession(ADMIN, ADMIN_PASSWORD), ADMIN_PASSWORD, 1L, 2L)
                .andExpect(status().isOk());
    }

    @AfterEach
    void restoreTheAdminsPassword() {
        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();
        admin.setPassword(this.passwordEncoder.encode(ADMIN_PASSWORD));
        admin.clearRecoveryLock();
        this.userRepository.save(admin);
    }

    @Test
    void questions_ofTheAdmin_needNoLogin() throws Exception {
        questions("admin")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.question1").value("Како се викаше вашето прво милениче?"))
                .andExpect(jsonPath("$.question2").value("Во кој град сте родени?"));
    }

    @Test
    void questions_forAMechanic_andForAnUnknownUsername_giveTheSameAnswer() throws Exception {
        createMechanic("rc.mechanic", "Механичар Обнова", "lozinka123");

        String mechanicMessage = questions("rc.mechanic")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ASK_ADMIN))
                .andReturn().getResponse().getContentAsString();
        String unknownMessage = questions("admn")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ASK_ADMIN))
                .andReturn().getResponse().getContentAsString();

        org.assertj.core.api.Assertions.assertThat(unknownMessage).isEqualTo(mechanicMessage);
    }

    @Test
    void reset_withCorrectAnswersInAnyCaseAndSpacing_setsTheNewPassword() throws Exception {
        reset("ADMIN", "  РЕКС", "скопје   ", "novaLozinka9").andExpect(status().isOk());

        login(ADMIN, ADMIN_PASSWORD).andExpect(status().isUnauthorized());
        login(ADMIN, "novaLozinka9").andExpect(status().isOk());
    }

    @Test
    void reset_withAWrongAnswer_isRefused_andThePasswordStays() throws Exception {
        reset(ADMIN, "Рекс", "Битола", "novaLozinka9")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SECURITY_ANSWERS_WRONG"))
                .andExpect(jsonPath("$.details.attemptsLeft").value(4));

        login(ADMIN, ADMIN_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void reset_fiveTimesWrong_locksRecovery_evenForCorrectAnswers() throws Exception {
        for (int attempt = 1; attempt <= 4; attempt++) {
            reset(ADMIN, "погрешно", "погрешно", "novaLozinka9").andExpect(status().isBadRequest());
        }
        reset(ADMIN, "погрешно", "погрешно", "novaLozinka9")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RECOVERY_LOCKED"))
                .andExpect(jsonPath("$.details.lockedUntil").exists());

        reset(ADMIN, "Рекс", "Скопје", "novaLozinka9")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RECOVERY_LOCKED"));
        questions(ADMIN).andExpect(jsonPath("$.code").value("RECOVERY_LOCKED"));
        login(ADMIN, ADMIN_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void reset_afterTheLockHasEnded_works() throws Exception {
        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();
        admin.setRecoveryLockedUntil(Instant.now().minusSeconds(1));
        this.userRepository.save(admin);

        reset(ADMIN, "Рекс", "Скопје", "novaLozinka9").andExpect(status().isOk());
    }

    @Test
    void reset_followsThePasswordRule_withoutCountingAnAttempt() throws Exception {
        reset(ADMIN, "погрешно", "погрешно", "abc")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.newPassword")
                        .value("Лозинката мора да има најмалку 8 знаци и барем една цифра."));

        org.assertj.core.api.Assertions.assertThat(
                this.userRepository.findByUsername(ADMIN).orElseThrow().getFailedRecoveryAttempts()).isZero();
    }

    @Test
    void anAdminWithoutQuestions_isToldToUseTheResetCommand() throws Exception {
        clearAdminQuestions();

        questions(ADMIN)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RECOVERY_NOT_SET_UP"));
    }

    private ResultActions questions(String username) throws Exception {
        return this.mockMvc.perform(withJson(post("/api/auth/recovery/questions"), json("username", username)));
    }

    private ResultActions reset(String username, String answer1, String answer2, String newPassword) throws Exception {
        return this.mockMvc.perform(withJson(post("/api/auth/recovery/reset"),
                json("username", username, "answer1", answer1, "answer2", answer2, "newPassword", newPassword)));
    }
}
