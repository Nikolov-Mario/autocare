package mk.ukim.finki.autocare.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.ApiErrorResponse;
import mk.ukim.finki.autocare.service.UserService;
import mk.ukim.finki.autocare.web.rest.ErrorMessages;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Runs on every request of a logged-in user and reads that user fresh from the database,
 * so a change made since the login counts at once:
 * <ul>
 *   <li>A deactivated user's session is ended and the request gets 401, whatever page they are on.</li>
 *   <li>The rest of the request sees the user's current name, username and state.</li>
 * </ul>
 * The login and recovery endpoints are left alone, so a browser with an ended session can log in again.
 */
class CurrentUserFilter extends OncePerRequestFilter {

    private final UserService userService;
    private final JsonSecurityErrorHandler errorHandler;
    private final SecurityContextHolderStrategy securityContextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();

    CurrentUserFilter(UserService userService, JsonSecurityErrorHandler errorHandler) {
        this.userService = userService;
        this.errorHandler = errorHandler;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.equals("/api/auth/login") || path.startsWith("/api/auth/recovery/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication authentication = this.securityContextHolderStrategy.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof User sessionUser)) {
            filterChain.doFilter(request, response);
            return;
        }

        Optional<User> current = this.userService.findSessionUser(sessionUser.getId());
        if (current.isEmpty()) {
            endSession(request);
            this.errorHandler.write(response, HttpServletResponse.SC_UNAUTHORIZED,
                    ApiErrorResponse.of("USER_DEACTIVATED", ErrorMessages.USER_DEACTIVATED));
            return;
        }

        User user = current.get();
        UsernamePasswordAuthenticationToken refreshed =
                UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities());
        refreshed.setDetails(authentication.getDetails());
        SecurityContext context = this.securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(refreshed);
        this.securityContextHolderStrategy.setContext(context);

        filterChain.doFilter(request, response);
    }

    private void endSession(HttpServletRequest request) {
        this.securityContextHolderStrategy.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
