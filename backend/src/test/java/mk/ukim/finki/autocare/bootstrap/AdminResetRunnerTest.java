package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.dto.AdminResetResult;
import mk.ukim.finki.autocare.service.PasswordRecoveryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The --reset-admin switch: only with it does a reset happen, and the password is printed once. */
@ExtendWith(MockitoExtension.class)
class AdminResetRunnerTest {

    @Mock
    private PasswordRecoveryService passwordRecoveryService;

    private final ByteArrayOutputStream printed = new ByteArrayOutputStream();

    private void run(String... args) {
        new AdminResetRunner(this.passwordRecoveryService)
                .run(new DefaultApplicationArguments(args), new PrintStream(this.printed, true, StandardCharsets.UTF_8));
    }

    @Test
    void withoutTheSwitch_nothingIsReset() {
        run();

        verify(this.passwordRecoveryService, never()).resetAdmin();
        assertThat(this.printed.toString(StandardCharsets.UTF_8)).isEmpty();
    }

    @Test
    void withTheSwitch_theAdminIsReset_andThePasswordPrintedOnce() {
        when(this.passwordRecoveryService.resetAdmin()).thenReturn(new AdminResetResult("admin", "Kx7mP2qRw9tz"));

        run("--reset-admin");

        String output = this.printed.toString(StandardCharsets.UTF_8);
        assertThat(output).contains("Temporary password:  Kx7mP2qRw9tz");
        assertThat(output.split("Kx7mP2qRw9tz", -1)).hasSize(2);
        assertThat(output).contains("Username:            admin");
    }

    @Test
    void isRequested_onlyByTheExactSwitch() {
        assertThat(AdminResetRunner.isRequested("--reset-admin")).isTrue();
        assertThat(AdminResetRunner.isRequested("--server.port=9092", "--reset-admin")).isTrue();
        assertThat(AdminResetRunner.isRequested()).isFalse();
        assertThat(AdminResetRunner.isRequested("--reset-admins")).isFalse();
    }
}
