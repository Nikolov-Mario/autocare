package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The whole app started with --reset-admin, as the documented command does: the temporary password is printed
 * once, the admin can log in with it, and the security questions are gone, so the setup screen comes next.
 */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(args = "--reset-admin")
@ActiveProfiles("test")
class AdminResetCommandTest {

    private static final Pattern PRINTED_PASSWORD = Pattern.compile("Temporary password: +(\\S+)");

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void theTemporaryPassword_isPrintedOnce_andWorks(CapturedOutput output) {
        Matcher printed = PRINTED_PASSWORD.matcher(output.getOut());
        assertThat(printed.find()).isTrue();
        String temporaryPassword = printed.group(1);
        assertThat(printed.find()).as("printed only once").isFalse();

        User admin = this.userRepository.findByUsername("admin").orElseThrow();
        assertThat(this.passwordEncoder.matches(temporaryPassword, admin.getPassword())).isTrue();
        assertThat(this.passwordEncoder.matches("admin1234", admin.getPassword())).isFalse();
        assertThat(admin.hasSecurityQuestions()).isFalse();
        assertThat(admin.getRecoveryLockedUntil()).isNull();
    }
}
