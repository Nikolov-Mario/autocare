package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Shared setup for the API tests: one Spring context on in-memory H2, logging in, and creating users.
 * All API test classes share the context and so the database: each test uses its own usernames.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTestSupport {

    static final String ADMIN = "admin";
    static final String ADMIN_PASSWORD = "admin1234";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    /**
     * Until the admin has security questions, every admin call but the setup gets 403.
     * Tests start with the questions set (answers "Рекс" and "Скопје"); a test that clears them sets the scene itself.
     */
    @BeforeEach
    void adminHasSecurityQuestions() throws Exception {
        if (!this.userRepository.findByUsername(ADMIN).orElseThrow().hasSecurityQuestions()) {
            chooseAdminQuestions(loginAndGetSession(ADMIN, ADMIN_PASSWORD), null, 1L, 2L)
                    .andExpect(status().isOk());
        }
    }

    ResultActions login(String username, String password) throws Exception {
        return this.mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("username", username, "password", password)));
    }

    MockHttpSession loginAndGetSession(String username, String password) throws Exception {
        MvcResult result = login(username, password).andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    /** A request with a JSON body and the CSRF token, as the React app sends it. */
    static MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    /** {@code json("a", "x", "b", null)} → {@code {"a": "x", "b": null}}. Values are strings or numbers. */
    static String json(Object... keysAndValues) {
        StringBuilder out = new StringBuilder("{");
        for (int i = 0; i < keysAndValues.length; i += 2) {
            if (i > 0) {
                out.append(", ");
            }
            Object value = keysAndValues[i + 1];
            String rendered = value == null || value instanceof Number
                    ? String.valueOf(value)
                    : "\"" + value.toString().replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
            out.append('"').append(keysAndValues[i]).append("\": ").append(rendered);
        }
        return out.append('}').toString();
    }

    /** The admin's recovery answers used by the tests: "Рекс" for the first question, "Скопје" for the second. */
    ResultActions chooseAdminQuestions(MockHttpSession admin, String currentPassword, Long question1Id,
                                       Long question2Id) throws Exception {
        return this.mockMvc.perform(withJson(post("/api/profile/security-questions"),
                json("currentPassword", currentPassword, "question1Id", question1Id, "answer1", "Рекс",
                        "question2Id", question2Id, "answer2", "Скопје")).session(admin));
    }

    void clearAdminQuestions() {
        User admin = this.userRepository.findByUsername(ADMIN).orElseThrow();
        admin.clearSecurityQuestions();
        this.userRepository.save(admin);
    }

    User createMechanic(String username, String name, String password) {
        return this.userRepository.findByUsername(username).orElseGet(() -> this.userRepository.save(
                new User(username, this.passwordEncoder.encode(password), name, Role.ROLE_MECHANIC)));
    }
}
