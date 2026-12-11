package mk.ukim.finki.autocare.config;

import jakarta.persistence.EntityManager;
import mk.ukim.finki.autocare.model.User;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * Fills in the audit fields of {@link mk.ukim.finki.autocare.model.BaseEntity}:
 * the logged-in user as "created by" / "changed by", and the shop clock's time as "created at" / "changed at".
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware", dateTimeProviderRef = "auditingDateTimeProvider")
public class JpaAuditingConfig {

    /**
     * The user who is logged in for the current request, or nobody at startup.
     * The session holds a detached copy of the user, so only its id is used, as a reference.
     */
    @Bean
    public AuditorAware<User> auditorAware(EntityManager entityManager) {
        return () -> Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
                .filter(Authentication::isAuthenticated)
                .map(Authentication::getPrincipal)
                .filter(User.class::isInstance)
                .map(User.class::cast)
                .map(user -> entityManager.getReference(User.class, user.getId()));
    }

    @Bean
    public DateTimeProvider auditingDateTimeProvider(Clock clock) {
        return () -> Optional.of(Instant.now(clock));
    }
}
