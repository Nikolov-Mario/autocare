package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.repository.SecurityQuestionRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What the app creates by itself when it starts, outside the dev profile.
 */
@SpringBootTest
@ActiveProfiles("test")
class StartupDataTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SecurityQuestionRepository securityQuestionRepository;

    @Autowired
    private DataInitializer dataInitializer;

    @Test
    void exactlyOneAdminExists_afterStartup() {
        assertThat(this.userRepository.countByRole(Role.ROLE_ADMIN)).isEqualTo(1);

        User admin = this.userRepository.findByUsername("admin").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ROLE_ADMIN);
        assertThat(admin.isActive()).isTrue();
        assertThat(admin.getPassword()).isNotEqualTo("admin1234").startsWith("$2");
    }

    @Test
    void runningTheInitializerAgain_doesNotAddASecondAdmin() {
        this.dataInitializer.run();

        assertThat(this.userRepository.countByRole(Role.ROLE_ADMIN)).isEqualTo(1);
    }

    @Test
    void theTenSecurityQuestions_areSeededInEveryProfile_once() {
        assertThat(this.securityQuestionRepository.count()).isEqualTo(10);

        this.dataInitializer.run();

        assertThat(this.securityQuestionRepository.count()).isEqualTo(10);
    }

    @Test
    void demoMechanics_areNotAddedOutsideTheDevProfile() {
        assertThat(this.userRepository.findByUsername("marko")).isEmpty();
        assertThat(this.userRepository.findByUsername("goran")).isEmpty();
    }

    @Test
    void recordsCreatedAtStartup_haveAuditTimesButNoUser() {
        User admin = this.userRepository.findByUsername("admin").orElseThrow();

        assertThat(admin.getCreatedAt()).isNotNull();
        assertThat(admin.getChangedAt()).isNotNull();
        assertThat(admin.getCreatedBy()).isNull();
        assertThat(admin.getChangedBy()).isNull();
    }
}
