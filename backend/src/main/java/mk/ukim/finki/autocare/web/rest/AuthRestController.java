package mk.ukim.finki.autocare.web.rest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.dto.CurrentUserResponse;
import mk.ukim.finki.autocare.model.dto.LoginDto;
import mk.ukim.finki.autocare.service.UserService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Login and the current user. Logout is POST /api/auth/logout, handled by Spring Security
 * (see WebSecurityConfig): it ends the session at once and answers 200.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserService userService;
    private final SecurityContextHolderStrategy securityContextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();

    public AuthRestController(AuthenticationManager authenticationManager,
                              SecurityContextRepository securityContextRepository,
                              UserService userService) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userService = userService;
    }

    /**
     * Checks the username and password and keeps the login in the session.
     * A wrong password or a deactivated account gets 401 with a Macedonian message.
     */
    @PostMapping("/login")
    public CurrentUserResponse login(@Valid @RequestBody LoginDto dto, HttpServletRequest request,
                                     HttpServletResponse response) {
        Authentication authentication = this.authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(dto.username(), dto.password()));

        // A new session id after login, so an id someone saw before the login is worth nothing.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = this.securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(authentication);
        this.securityContextHolderStrategy.setContext(context);
        this.securityContextRepository.saveContext(context, request, response);

        User user = (User) authentication.getPrincipal();
        return this.userService.findCurrent(user.getId());
    }

    /**
     * The logged-in user, read fresh from the database. Without a login: 401.
     * For the admin without security questions it says so, and the app shows only the setup screen.
     */
    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal User user) {
        return this.userService.findCurrent(user.getId());
    }
}
