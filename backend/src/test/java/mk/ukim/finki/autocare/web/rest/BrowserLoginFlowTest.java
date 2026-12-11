package mk.ukim.finki.autocare.web.rest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The login round trip as the React app does it, against a real server with a real cookie jar:
 * the first response hands out the XSRF-TOKEN cookie, every POST sends it back in the X-XSRF-TOKEN header,
 * and the JSESSIONID cookie keeps the login.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class BrowserLoginFlowTest {

    private static final String ADMIN_LOGIN = "{\"username\": \"admin\", \"password\": \"admin1234\"}";

    @Value("${local.server.port}")
    private int port;

    private CookieManager cookies;
    private HttpClient browser;

    @BeforeEach
    void openBrowser() {
        this.cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        this.browser = HttpClient.newBuilder().cookieHandler(this.cookies).build();
    }

    @Test
    void firstVisit_logIn_logOut_andLogInAgain() throws Exception {
        HttpResponse<String> firstVisit = get("/api/auth/me");
        assertThat(firstVisit.statusCode()).isEqualTo(401);
        assertThat(cookie("XSRF-TOKEN")).isNotNull();

        assertThat(post("/api/auth/login", ADMIN_LOGIN, true).statusCode()).isEqualTo(200);
        assertThat(cookie("JSESSIONID")).isNotNull();

        HttpResponse<String> me = get("/api/auth/me");
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(me.body()).contains("\"username\":\"admin\"");

        assertThat(post("/api/auth/logout", "", true).statusCode()).isEqualTo(200);
        assertThat(get("/api/auth/me").statusCode()).isEqualTo(401);

        // Logout removes the CSRF cookie; the next response (the 401 above) handed out a new one.
        assertThat(cookie("XSRF-TOKEN")).isNotNull();
        assertThat(post("/api/auth/login", ADMIN_LOGIN, true).statusCode()).isEqualTo(200);
    }

    @Test
    void loginWithoutTheCsrfHeader_isRejectedEvenWithTheCookie() throws Exception {
        get("/api/auth/me");
        assertThat(cookie("XSRF-TOKEN")).isNotNull();

        HttpResponse<String> response = post("/api/auth/login", ADMIN_LOGIN, false);

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("CSRF_TOKEN_INVALID");
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return this.browser.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json, boolean withCsrfHeader)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (withCsrfHeader) {
            request.header("X-XSRF-TOKEN", cookie("XSRF-TOKEN"));
        }
        return this.browser.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String cookie(String name) {
        return this.cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(name))
                .map(HttpCookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + this.port + path);
    }
}
