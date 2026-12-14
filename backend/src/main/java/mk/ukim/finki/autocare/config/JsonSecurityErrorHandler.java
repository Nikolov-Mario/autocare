package mk.ukim.finki.autocare.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.autocare.model.dto.ApiErrorResponse;
import mk.ukim.finki.autocare.web.rest.ErrorMessages;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * Answers requests that the security filters stop before they reach a controller,
 * in the same JSON shape as the global error handler:
 * <ul>
 *   <li>401 when nobody is logged in, or the session has ended (8 hours idle, or logged out)</li>
 *   <li>403 when the CSRF token is missing or wrong, or the user's role may not open the address</li>
 * </ul>
 */
@Component
public class JsonSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper jsonMapper;

    public JsonSecurityErrorHandler(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        write(response, HttpServletResponse.SC_UNAUTHORIZED,
                ApiErrorResponse.of("UNAUTHORIZED", ErrorMessages.UNAUTHORIZED));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        ApiErrorResponse body = accessDeniedException instanceof CsrfException
                ? ApiErrorResponse.of("CSRF_TOKEN_INVALID", ErrorMessages.CSRF_TOKEN_INVALID)
                : ApiErrorResponse.of("FORBIDDEN", ErrorMessages.FORBIDDEN);
        write(response, HttpServletResponse.SC_FORBIDDEN, body);
    }

    /** Writes an error in the API's JSON shape, for filters that answer before any controller runs. */
    public void write(HttpServletResponse response, int status, ApiErrorResponse body) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        this.jsonMapper.writeValue(response.getOutputStream(), body);
    }
}
