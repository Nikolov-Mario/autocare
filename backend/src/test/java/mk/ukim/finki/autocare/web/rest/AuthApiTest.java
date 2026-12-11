package mk.ukim.finki.autocare.web.rest;

import jakarta.servlet.http.Cookie;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Login, logout, the current user, CSRF protection and the session timeout, through the HTTP API.
 * The browser's own cookie round trip is checked in {@link BrowserLoginFlowTest}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiTest {

    private static final String MECHANIC = "test.mechanic";
    private static final String DEACTIVATED = "test.deactivated";
    private static final String PASSWORD = "lozinka123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createTestUsers() {
        createUserIfMissing(MECHANIC, "Тест Механичар", true);
        createUserIfMissing(DEACTIVATED, "Тест Деактивиран", false);
    }

    @Test
    void login_withCorrectPassword_returnsTheUserWithoutPassword() throws Exception {
        login("admin", "admin1234")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.name").value("Никола Трајковски"))
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void login_asMechanic_returnsTheMechanicRole() throws Exception {
        login(MECHANIC, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ROLE_MECHANIC"));
    }

    @Test
    void login_withWrongPassword_isRejectedWith401() throws Exception {
        login("admin", "wrong-password")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value(ErrorMessages.BAD_CREDENTIALS));
    }

    @Test
    void login_withUnknownUsername_isRejectedLikeAWrongPassword() throws Exception {
        login("nobody", "whatever1")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
    }

    @Test
    void login_asDeactivatedUser_isRefused() throws Exception {
        login(DEACTIVATED, PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("USER_DEACTIVATED"))
                .andExpect(jsonPath("$.message").value(ErrorMessages.USER_DEACTIVATED));
    }

    @Test
    void login_asDeactivatedUserWithWrongPassword_doesNotRevealTheDeactivation() throws Exception {
        login(DEACTIVATED, "wrong-password")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("BAD_CREDENTIALS"));
    }

    @Test
    void login_withEmptyFields_returnsAMessagePerField() throws Exception {
        login("", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.username").value("Внесете корисничко име."))
                .andExpect(jsonPath("$.fieldErrors.password").value("Внесете лозинка."));
    }

    @Test
    void me_withoutLogin_isRejectedWith401() throws Exception {
        this.mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value(ErrorMessages.UNAUTHORIZED));
    }

    @Test
    void me_afterLogin_returnsTheLoggedInUser() throws Exception {
        MockHttpSession session = loginAndGetSession(MECHANIC, PASSWORD);

        this.mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(MECHANIC))
                .andExpect(jsonPath("$.name").value("Тест Механичар"));
    }

    @Test
    void post_withoutCsrfToken_isRejectedWith403() throws Exception {
        this.mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("admin", "admin1234")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
    }

    @Test
    void post_withWrongCsrfToken_isRejectedWith403() throws Exception {
        this.mockMvc.perform(post("/api/auth/login")
                        .cookie(new Cookie("XSRF-TOKEN", "token-in-cookie"))
                        .header("X-XSRF-TOKEN", "a-different-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("admin", "admin1234")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_TOKEN_INVALID"));
    }

    @Test
    void logout_endsTheSessionAtOnce() throws Exception {
        MockHttpSession session = loginAndGetSession("admin", "admin1234");

        this.mockMvc.perform(post("/api/auth/logout").session(session).with(csrf()))
                .andExpect(status().isOk());

        this.mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unknownApiAddress_withoutLogin_isRejectedWith401() throws Exception {
        this.mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sessionTimeout_isEightHours(@Value("${server.servlet.session.timeout}") Duration timeout) {
        assertThat(timeout).isEqualTo(Duration.ofHours(8));
    }

    private ResultActions login(String username, String password) throws Exception {
        return this.mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(username, password)));
    }

    private MockHttpSession loginAndGetSession(String username, String password) throws Exception {
        MvcResult result = login(username, password).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    private static String loginJson(String username, String password) {
        return "{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password);
    }

    private void createUserIfMissing(String username, String name, boolean active) {
        if (this.userRepository.findByUsername(username).isPresent()) {
            return;
        }
        User user = new User(username, this.passwordEncoder.encode(PASSWORD), name, Role.ROLE_MECHANIC);
        user.setActive(active);
        this.userRepository.save(user);
    }
}
