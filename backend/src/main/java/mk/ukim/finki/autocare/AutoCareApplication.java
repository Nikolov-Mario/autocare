package mk.ukim.finki.autocare;

import mk.ukim.finki.autocare.bootstrap.AdminResetRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.stream.Stream;

@SpringBootApplication
public class AutoCareApplication {

    public static void main(String[] args) {
        if (AdminResetRunner.isRequested(args)) {
            resetAdmin(args);
            return;
        }
        SpringApplication.run(AutoCareApplication.class, args);
    }

    /**
     * The command-line admin reset (see AdminResetRunner). It starts without the web server, so it doesn't clash
     * with a running AutoCare, and without printing SQL, so the temporary password is easy to find. Then it exits.
     */
    private static void resetAdmin(String[] args) {
        String[] resetArgs = Stream.concat(Arrays.stream(args), Stream.of("--spring.jpa.show-sql=false"))
                .toArray(String[]::new);
        ConfigurableApplicationContext context = new SpringApplicationBuilder(AutoCareApplication.class)
                .web(WebApplicationType.NONE)
                .run(resetArgs);
        System.exit(SpringApplication.exit(context));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}
