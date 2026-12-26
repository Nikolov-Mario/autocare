package mk.ukim.finki.autocare.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.autocare.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.context.DelegatingSecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;

/**
 * Login is kept in a server session (the JSESSIONID cookie, which scripts can't read).
 * The React app logs in and out through JSON endpoints under /api/auth.
 * <ul>
 *   <li>Everything under /api needs a login, except POST /api/auth/login and the "Forgot password?" calls
 *       under /api/auth/recovery. Without one the answer is 401.</li>
 *   <li>Every request reads the logged-in user fresh from the database (CurrentUserFilter), so a deactivated
 *       user's session ends at their next request.</li>
 *   <li>CSRF protection is on: the token comes in the XSRF-TOKEN cookie and goes back in the X-XSRF-TOKEN header.</li>
 *   <li>Sessions end after 8 hours without activity (server.servlet.session.timeout).</li>
 *   <li>Admin-only areas are closed by a URL rule here and by {@code @PreAuthorize("hasRole('ADMIN')")}.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

    private final JsonSecurityErrorHandler errorHandler;

    public WebSecurityConfig(JsonSecurityErrorHandler errorHandler) {
        this.errorHandler = errorHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityContextRepository securityContextRepository,
                                                   UserService userService) {
        http
                .csrf(csrf -> csrf.spa())
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .addFilterAfter(new CurrentUserFilter(userService, this.errorHandler), AnonymousAuthenticationFilter.class)
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/recovery/**").permitAll()
                        // The plate lookup, and the vehicle and the history opened from it, have no owner or customer
                        // fields, so mechanics may use them; the rest of /api/vehicles is admin-only. This rule has
                        // to come before that one.
                        .requestMatchers(HttpMethod.GET, "/api/vehicles/lookup", "/api/vehicles/lookup/{id:[0-9]+}",
                                "/api/vehicles/lookup/*/history")
                        .hasAnyRole("ADMIN", "MECHANIC")
                        .requestMatchers("/api/users/**", "/api/customers/**", "/api/vehicles/**",
                                "/api/dashboard/**", "/api/history/**", "/api/profile/security-questions")
                        .hasRole("ADMIN")
                        // The make list is read by everyone; adding, renaming and deleting makes is admin-only.
                        .requestMatchers(HttpMethod.GET, "/api/makes").authenticated()
                        .requestMatchers("/api/makes/**").hasRole("ADMIN")
                        // The admin's board, walk-ins, bookings and assigning are admin-only; mechanics use the rest
                        // of /api/work-orders for their own jobs.
                        .requestMatchers("/api/work-orders/board", "/api/work-orders/add",
                                "/api/work-orders/bookings/**", "/api/work-orders/*/assign")
                        .hasRole("ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(this.errorHandler)
                        .accessDeniedHandler(this.errorHandler))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_OK)))
                .requestCache(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable);
        return http.build();
    }

    /** Where the login is kept between requests: the HTTP session. */
    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new DelegatingSecurityContextRepository(
                new RequestAttributeSecurityContextRepository(),
                new HttpSessionSecurityContextRepository());
    }

    /**
     * Checks the username and password against the users table.
     * The password is checked before the account's state, so a wrong password never reveals
     * that an account exists or is deactivated. A deactivated user with the right password is refused.
     */
    @Bean
    public AuthenticationManager authenticationManager(UserService userService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setPreAuthenticationChecks(user -> {
        });
        provider.setPostAuthenticationChecks(new AccountStatusUserDetailsChecker());
        return new ProviderManager(provider);
    }
}
