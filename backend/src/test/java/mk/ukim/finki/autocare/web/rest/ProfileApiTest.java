package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * My profile: changing your own password, and the admin's security questions.
 */
class ProfileApiTest extends ApiTestSupport {

    private static final String PASSWORD = "lozinka123";

    @Test
    void changePassword_withAWrongCurrentPassword_isRefused() throws Exception {
        createMechanic("pa.wrong", "Профил Погрешна", PASSWORD);
        MockHttpSession mechanic = loginAndGetSession("pa.wrong", PASSWORD);

        this.mockMvc.perform(withJson(post("/api/profile/password"),
                        json("currentPassword", "notMine123", "newPassword", "novaLozinka9")).session(mechanic))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CURRENT_PASSWORD_WRONG"))
                .andExpect(jsonPath("$.fieldErrors.currentPassword").value("Тековната лозинка не е точна."));

        login("pa.wrong", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void changePassword_withTheCurrentPassword_worksAtTheNextLogin() throws Exception {
        createMechanic("pa.change", "Профил Промена", PASSWORD);
        MockHttpSession mechanic = loginAndGetSession("pa.change", PASSWORD);

        this.mockMvc.perform(withJson(post("/api/profile/password"),
                        json("currentPassword", PASSWORD, "newPassword", "новаЛозинка7")).session(mechanic))
                .andExpect(status().isOk());

        login("pa.change", PASSWORD).andExpect(status().isUnauthorized());
        login("pa.change", "новаЛозинка7").andExpect(status().isOk());
    }

    @Test
    void changePassword_followsThePasswordRule() throws Exception {
        createMechanic("pa.rule", "Профил Правило", PASSWORD);
        MockHttpSession mechanic = loginAndGetSession("pa.rule", PASSWORD);

        this.mockMvc.perform(withJson(post("/api/profile/password"),
                        json("currentPassword", PASSWORD, "newPassword", "kratka")).session(mechanic))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword")
                        .value("Лозинката мора да има најмалку 8 знаци и барем една цифра."));
    }

    @Test
    void securityQuestions_areForTheAdminOnly() throws Exception {
        createMechanic("pa.mechanic", "Профил Механичар", PASSWORD);
        MockHttpSession mechanic = loginAndGetSession("pa.mechanic", PASSWORD);

        this.mockMvc.perform(get("/api/profile/security-questions").session(mechanic))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(withJson(post("/api/profile/security-questions"),
                        json("question1Id", 1, "answer1", "а", "question2Id", 2, "answer2", "б")).session(mechanic))
                .andExpect(status().isForbidden());
    }

    @Test
    void securityQuestions_listTheTenPresetQuestions_andTheAdminsPicks() throws Exception {
        MockHttpSession admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);
        chooseAdminQuestions(admin, ADMIN_PASSWORD, 3L, 5L).andExpect(status().isOk());

        this.mockMvc.perform(get("/api/profile/security-questions").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions.length()").value(10))
                .andExpect(jsonPath("$.questions[0].text").value("Како се викаше вашето прво милениче?"))
                .andExpect(jsonPath("$.question1Id").value(3))
                .andExpect(jsonPath("$.question2Id").value(5));
    }

    @Test
    void choose_theSameQuestionTwice_isRefused() throws Exception {
        MockHttpSession admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);

        chooseAdminQuestions(admin, ADMIN_PASSWORD, 4L, 4L)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SECURITY_QUESTIONS_SAME"))
                .andExpect(jsonPath("$.fieldErrors.question2Id").value("Изберете две различни прашања."));
    }

    @Test
    void choose_storesTheAnswersHashed() throws Exception {
        MockHttpSession admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);

        chooseAdminQuestions(admin, ADMIN_PASSWORD, 1L, 2L).andExpect(status().isOk());

        User saved = this.userRepository.findByUsername(ADMIN).orElseThrow();
        assertThat(saved.getSecurityAnswer1Hash()).startsWith("$2").doesNotContain("Рекс");
        assertThat(saved.getSecurityAnswer2Hash()).startsWith("$2").doesNotContain("Скопје");
    }

    @Test
    void choose_whenQuestionsAreAlreadySet_asksForTheCurrentPassword() throws Exception {
        MockHttpSession admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);
        chooseAdminQuestions(admin, ADMIN_PASSWORD, 1L, 2L).andExpect(status().isOk());

        chooseAdminQuestions(admin, null, 6L, 7L)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CURRENT_PASSWORD_REQUIRED"))
                .andExpect(jsonPath("$.fieldErrors.currentPassword").value("Внесете ја тековната лозинка."));
        chooseAdminQuestions(admin, "wrong1234", 6L, 7L)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CURRENT_PASSWORD_WRONG"));
        chooseAdminQuestions(admin, ADMIN_PASSWORD, 6L, 7L).andExpect(status().isOk());

        User saved = this.userRepository.findByUsername(ADMIN).orElseThrow();
        assertThat(saved.getSecurityQuestion1().getId()).isEqualTo(6L);
    }

    @Test
    void choose_onTheFirstSetup_doesNotAskForThePassword() throws Exception {
        clearAdminQuestions();
        MockHttpSession admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);

        chooseAdminQuestions(admin, null, 1L, 2L).andExpect(status().isOk());

        assertThat(this.userRepository.findByUsername(ADMIN).orElseThrow().hasSecurityQuestions()).isTrue();
    }

    @Test
    void choose_withAnEmptyAnswer_isRefused() throws Exception {
        MockHttpSession admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);

        this.mockMvc.perform(withJson(post("/api/profile/security-questions"),
                        json("currentPassword", ADMIN_PASSWORD, "question1Id", 1, "answer1", " ",
                                "question2Id", 2, "answer2", "Скопје")).session(admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.answer1").value("Внесете одговор."));
    }
}
