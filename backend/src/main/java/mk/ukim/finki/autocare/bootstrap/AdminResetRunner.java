package mk.ukim.finki.autocare.bootstrap;

import lombok.extern.slf4j.Slf4j;
import mk.ukim.finki.autocare.model.dto.AdminResetResult;
import mk.ukim.finki.autocare.service.PasswordRecoveryService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.PrintStream;
import java.util.Arrays;

/**
 * The last-resort admin reset, for when the admin has forgotten both the password and the security answers:
 * <pre>
 *   backend\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--reset-admin"
 * </pre>
 * With {@code --reset-admin} the app starts without its web server (see AutoCareApplication), so this also
 * works while AutoCare is running. It sets a random temporary password and prints it once, clears the recovery
 * lock, removes the security questions, and then the app exits. Runs after {@link DataInitializer}.
 */
@Slf4j
@Component
@Order(DataInitializer.ORDER + 1)
public class AdminResetRunner implements ApplicationRunner {

    static final String OPTION = "reset-admin";

    private final PasswordRecoveryService passwordRecoveryService;

    public AdminResetRunner(PasswordRecoveryService passwordRecoveryService) {
        this.passwordRecoveryService = passwordRecoveryService;
    }

    /** True when the program arguments ask for the reset. */
    public static boolean isRequested(String... args) {
        return Arrays.asList(args).contains("--" + OPTION);
    }

    @Override
    public void run(ApplicationArguments args) {
        run(args, System.out);
    }

    /**
     * Prints to the console, not to the log, so the password isn't kept in log files.
     * The text is plain English on purpose: a Windows console can't show Cyrillic in its default code page.
     */
    void run(ApplicationArguments args, PrintStream out) {
        if (!args.containsOption(OPTION)) {
            return;
        }
        AdminResetResult result = this.passwordRecoveryService.resetAdmin();
        log.info("The admin account '{}' was reset from the command line", result.username());

        String line = "=".repeat(72);
        out.println();
        out.println(line);
        out.println(" AutoCare admin reset");
        out.println();
        out.println("   Username:            " + result.username());
        out.println("   Temporary password:  " + result.temporaryPassword());
        out.println();
        out.println(" The password is shown only this once. Recovery is unlocked and the");
        out.println(" security questions are removed: at the next login the admin picks new");
        out.println(" ones, and can then change this password in My profile.");
        out.println(line);
        out.println();
    }
}
