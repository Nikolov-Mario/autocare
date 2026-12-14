package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The users screen's API: list and search, add a mechanic, edit, reset a password, deactivate and reactivate.
 */
class UserApiTest extends ApiTestSupport {

    private static final String PASSWORD = "lozinka123";

    private MockHttpSession admin;

    @BeforeEach
    void logInAsAdmin() throws Exception {
        this.admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);
    }

    @Test
    void list_isPaginatedBy20_withTheAdminFirst() throws Exception {
        this.mockMvc.perform(get("/api/users").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.content[0].username").value(ADMIN))
                .andExpect(jsonPath("$.content[0].role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.content[0].active").value(true))
                .andExpect(jsonPath("$.content[0].password").doesNotExist());
    }

    @Test
    void search_findsByPartOfTheName() throws Exception {
        createMechanic("ua.marko", "Марко Претражувачки", PASSWORD);
        createMechanic("ua.stefan", "Стефан Пробни", PASSWORD);

        this.mockMvc.perform(get("/api/users").param("search", "Претражув").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].username").value("ua.marko"));
    }

    @Test
    void search_findsByPartOfTheUsername_ignoringCase() throws Exception {
        createMechanic("ua.marko", "Марко Претражувачки", PASSWORD);
        createMechanic("ua.stefan", "Стефан Пробни", PASSWORD);

        this.mockMvc.perform(get("/api/users").param("search", "UA.STE").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].username").value("ua.stefan"));
    }

    @Test
    void add_createsAMechanic_evenWhenTheAdminRoleIsSent() throws Exception {
        String body = json("name", "Ана Тестовска", "username", "ua.ana", "password", "ana12345", "role", "ROLE_ADMIN");

        this.mockMvc.perform(withJson(post("/api/users/add"), body).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ua.ana"))
                .andExpect(jsonPath("$.role").value("ROLE_MECHANIC"))
                .andExpect(jsonPath("$.active").value(true));

        assertThat(this.userRepository.countByRole(Role.ROLE_ADMIN)).isEqualTo(1);
        login("ua.ana", "ana12345").andExpect(status().isOk());
    }

    @Test
    void add_withAPasswordThatBreaksTheRule_isRefusedWithTheReason() throws Exception {
        this.mockMvc.perform(withJson(post("/api/users/add"),
                        json("name", "Ана", "username", "ua.short", "password", "abc")).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.password")
                        .value("Лозинката мора да има најмалку 8 знаци и барем една цифра."));

        this.mockMvc.perform(withJson(post("/api/users/add"),
                        json("name", "Ана", "username", "ua.nodigit", "password", "abcdefgh")).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").value("Лозинката мора да има барем една цифра."));
    }

    @Test
    void add_storesTheUsernameInLowerCase_andTheLoginIgnoresCase() throws Exception {
        this.mockMvc.perform(withJson(post("/api/users/add"),
                        json("name", "Перо Трајков", "username", "Pero.T", "password", PASSWORD)).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("pero.t"));

        login("PERO.T", PASSWORD).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("pero.t"));
    }

    @Test
    void add_withSpacesOrCyrillicInTheUsername_isRefused() throws Exception {
        for (String username : new String[]{"Pero Trajkov", "перо", "ab", ""}) {
            this.mockMvc.perform(withJson(post("/api/users/add"),
                            json("name", "Перо Трајков", "username", username, "password", PASSWORD)).session(this.admin))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.username").exists());
        }
    }

    @Test
    void add_withAUsernameThatExistsInAnotherCase_isRefused() throws Exception {
        createMechanic("ua.taken", "Зафатен Корисник", PASSWORD);

        this.mockMvc.perform(withJson(post("/api/users/add"),
                        json("name", "Друг Корисник", "username", "UA.Taken", "password", PASSWORD)).session(this.admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.fieldErrors.username").value("Корисничкото име „ua.taken“ е веќе зафатено."));
    }

    @Test
    void add_withoutAName_isRefused() throws Exception {
        this.mockMvc.perform(withJson(post("/api/users/add"),
                        json("name", " ", "username", "ua.noname", "password", PASSWORD)).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").value("Внесете име и презиме."));
    }

    @Test
    void edit_changesTheNameAndUsername() throws Exception {
        User mechanic = createMechanic("ua.edit", "Пред Измена", PASSWORD);

        this.mockMvc.perform(withJson(put("/api/users/edit/" + mechanic.getId()),
                        json("name", "  По   Измена ", "username", "UA.Edited")).session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("По Измена"))
                .andExpect(jsonPath("$.username").value("ua.edited"));

        login("ua.edited", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void edit_ofTheAdminsOwnAccount_isAllowed() throws Exception {
        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();
        String originalName = admin.getName();
        try {
            this.mockMvc.perform(withJson(put("/api/users/edit/" + admin.getId()),
                            json("name", "Нов Сопственик", "username", ADMIN)).session(this.admin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Нов Сопственик"))
                    .andExpect(jsonPath("$.role").value("ROLE_ADMIN"));

            // The header reads the logged-in user fresh, so the new name shows at once.
            this.mockMvc.perform(get("/api/auth/me").session(this.admin))
                    .andExpect(jsonPath("$.name").value("Нов Сопственик"));
        } finally {
            this.mockMvc.perform(withJson(put("/api/users/edit/" + admin.getId()),
                    json("name", originalName, "username", ADMIN)).session(this.admin));
        }
    }

    @Test
    void edit_toAUsernameThatIsTaken_isRefused() throws Exception {
        createMechanic("ua.first", "Прв Корисник", PASSWORD);
        User second = createMechanic("ua.second", "Втор Корисник", PASSWORD);

        this.mockMvc.perform(withJson(put("/api/users/edit/" + second.getId()),
                        json("name", "Втор Корисник", "username", "ua.first")).session(this.admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USERNAME_ALREADY_EXISTS"));
    }

    @Test
    void resetPassword_theOldOneFails_andTheNewOneWorks() throws Exception {
        User mechanic = createMechanic("ua.reset", "Ресет Механичар", PASSWORD);

        this.mockMvc.perform(withJson(post("/api/users/" + mechanic.getId() + "/password"),
                        json("newPassword", "novaLozinka9")).session(this.admin))
                .andExpect(status().isOk());

        login("ua.reset", PASSWORD).andExpect(status().isUnauthorized());
        login("ua.reset", "novaLozinka9").andExpect(status().isOk());
    }

    @Test
    void resetPassword_followsThePasswordRule() throws Exception {
        User mechanic = createMechanic("ua.reset.rule", "Ресет Правило", PASSWORD);

        this.mockMvc.perform(withJson(post("/api/users/" + mechanic.getId() + "/password"),
                        json("newPassword", "12345678")).session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").value("Лозинката мора да има барем една буква."));
    }

    @Test
    void resetPassword_ofTheAdmin_isRefused() throws Exception {
        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();

        this.mockMvc.perform(withJson(post("/api/users/" + admin.getId() + "/password"),
                        json("newPassword", "novaLozinka9")).session(this.admin))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ADMIN_PASSWORD_RESET_NOT_ALLOWED"));
    }

    @Test
    void deactivate_theAdmin_isRefused() throws Exception {
        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();

        this.mockMvc.perform(withJson(post("/api/users/" + admin.getId() + "/deactivate"), "").session(this.admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ADMIN_CANNOT_BE_DEACTIVATED"));

        assertThat(this.userRepository.findByUsername(ADMIN).orElseThrow().isActive()).isTrue();
    }

    @Test
    void deactivate_endsTheUsersOpenSession_andReactivateLetsThemLogInAgain() throws Exception {
        User mechanic = createMechanic("ua.session", "Сесија Механичар", PASSWORD);
        MockHttpSession mechanicSession = loginAndGetSession("ua.session", PASSWORD);
        this.mockMvc.perform(get("/api/auth/me").session(mechanicSession)).andExpect(status().isOk());

        this.mockMvc.perform(withJson(post("/api/users/" + mechanic.getId() + "/deactivate"), "").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        this.mockMvc.perform(get("/api/auth/me").session(mechanicSession))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("USER_DEACTIVATED"));
        assertThat(mechanicSession.isInvalid()).isTrue();
        login("ua.session", PASSWORD).andExpect(jsonPath("$.code").value("USER_DEACTIVATED"));

        this.mockMvc.perform(withJson(post("/api/users/" + mechanic.getId() + "/reactivate"), "").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        login("ua.session", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void deactivatedUsers_stayInTheList_markedInactive() throws Exception {
        User mechanic = createMechanic("ua.inactive", "Неактивен Механичар", PASSWORD);
        this.mockMvc.perform(withJson(post("/api/users/" + mechanic.getId() + "/deactivate"), "").session(this.admin));

        this.mockMvc.perform(get("/api/users").param("search", "ua.inactive").session(this.admin))
                .andExpect(jsonPath("$.content[0].active").value(false));
    }

    @Test
    void mechanic_cannotUseTheUsersApi() throws Exception {
        User other = createMechanic("ua.other", "Друг Механичар", PASSWORD);
        createMechanic("ua.mechanic", "Обичен Механичар", PASSWORD);
        MockHttpSession mechanic = loginAndGetSession("ua.mechanic", PASSWORD);

        this.mockMvc.perform(get("/api/users").session(mechanic))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        this.mockMvc.perform(withJson(post("/api/users/add"),
                        json("name", "Ново", "username", "ua.sneaky", "password", PASSWORD)).session(mechanic))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(withJson(post("/api/users/" + other.getId() + "/deactivate"), "").session(mechanic))
                .andExpect(status().isForbidden());
    }

    @Test
    void withoutLogin_theUsersApiAnswers401() throws Exception {
        this.mockMvc.perform(get("/api/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void list_neverContainsRecoveryFields() throws Exception {
        this.mockMvc.perform(get("/api/users").session(this.admin))
                .andExpect(jsonPath("$.content[0].securityAnswer1Hash").doesNotExist())
                .andExpect(jsonPath("$.content[0].failedRecoveryAttempts").doesNotExist());
    }
}
