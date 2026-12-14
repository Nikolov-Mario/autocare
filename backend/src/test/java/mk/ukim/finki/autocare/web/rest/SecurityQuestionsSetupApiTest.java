package mk.ukim.finki.autocare.web.rest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The forced setup: while the admin has no security questions, only the setup screen's calls work.
 */
class SecurityQuestionsSetupApiTest extends ApiTestSupport {

    private MockHttpSession admin;

    @BeforeEach
    void adminWithoutQuestions() throws Exception {
        clearAdminQuestions();
        this.admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);
    }

    @Test
    void login_andMe_sayThatTheQuestionsAreRequired() throws Exception {
        login(ADMIN, ADMIN_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.securityQuestionsRequired").value(true));
        this.mockMvc.perform(get("/api/auth/me").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.securityQuestionsRequired").value(true));
    }

    @Test
    void everyOtherCall_isRefusedWith403() throws Exception {
        this.mockMvc.perform(get("/api/users").session(this.admin))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SECURITY_QUESTIONS_REQUIRED"))
                .andExpect(jsonPath("$.message").value(ErrorMessages.SECURITY_QUESTIONS_REQUIRED));
        this.mockMvc.perform(withJson(post("/api/profile/password"),
                        json("currentPassword", ADMIN_PASSWORD, "newPassword", "novaLozinka9")).session(this.admin))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SECURITY_QUESTIONS_REQUIRED"));
    }

    @Test
    void theSetupScreensCalls_work_andAfterwardsEverythingWorks() throws Exception {
        this.mockMvc.perform(get("/api/profile/security-questions").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(10))
                .andExpect(jsonPath("$.question1Id").isEmpty());

        chooseAdminQuestions(this.admin, null, 2L, 4L).andExpect(status().isOk());

        this.mockMvc.perform(get("/api/auth/me").session(this.admin))
                .andExpect(jsonPath("$.securityQuestionsRequired").value(false));
        this.mockMvc.perform(get("/api/users").session(this.admin)).andExpect(status().isOk());
    }

    @Test
    void logout_works_duringTheSetup() throws Exception {
        this.mockMvc.perform(withJson(post("/api/auth/logout"), "").session(this.admin))
                .andExpect(status().isOk());
        this.mockMvc.perform(get("/api/auth/me").session(this.admin)).andExpect(status().isUnauthorized());
    }

    @Test
    void aMechanic_isNeverAskedForQuestions() throws Exception {
        createMechanic("sq.mechanic", "Без Прашања", "lozinka123");

        login("sq.mechanic", "lozinka123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.securityQuestionsRequired").value(false));
    }
}
