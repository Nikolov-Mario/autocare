package mk.ukim.finki.autocare.bootstrap;

import lombok.extern.slf4j.Slf4j;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Runs at every startup.
 * <ul>
 *   <li>Always: makes sure the one admin account exists. It is never created twice.</li>
 *   <li>With the {@code dev} profile, on an empty database only: adds the demo mechanics.
 *       A database that already has users is left alone, so nothing typed in the app is overwritten.</li>
 * </ul>
 * The demo logins are listed in the root README.md.
 */
@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    static final String ADMIN_USERNAME = "admin";
    static final String ADMIN_PASSWORD = "admin1234";
    static final String ADMIN_NAME = "Никола Трајковски";

    private record DemoUser(String username, String password, String name, boolean active) {
    }

    private static final List<DemoUser> DEMO_MECHANICS = List.of(
            new DemoUser("marko", "marko1234", "Марко Петровски", true),
            new DemoUser("stefan", "stefan1234", "Стефан Илиевски", true),
            new DemoUser("dejan", "dejan1234", "Дејан Николовски", true),
            new DemoUser("goran", "goran1234", "Горан Ристовски", false));

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder, Environment environment) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(String... args) {
        boolean emptyDatabase = this.userRepository.count() == 0;

        ensureAdminExists();

        if (emptyDatabase && this.environment.matchesProfiles("dev")) {
            addDemoMechanics();
        }
    }

    private void ensureAdminExists() {
        if (this.userRepository.existsByRole(Role.ROLE_ADMIN)) {
            return;
        }
        this.userRepository.save(new User(ADMIN_USERNAME, this.passwordEncoder.encode(ADMIN_PASSWORD), ADMIN_NAME,
                Role.ROLE_ADMIN));
        log.info("Created the admin account '{}'", ADMIN_USERNAME);
    }

    private void addDemoMechanics() {
        for (DemoUser demo : DEMO_MECHANICS) {
            User mechanic = new User(demo.username(), this.passwordEncoder.encode(demo.password()), demo.name(),
                    Role.ROLE_MECHANIC);
            mechanic.setActive(demo.active());
            this.userRepository.save(mechanic);
        }
        log.info("Added {} demo mechanics", DEMO_MECHANICS.size());
    }
}
