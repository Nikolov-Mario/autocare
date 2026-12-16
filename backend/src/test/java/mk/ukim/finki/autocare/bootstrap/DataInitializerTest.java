package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.SecurityQuestion;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.MakeRepository;
import mk.ukim.finki.autocare.repository.SecurityQuestionRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Which accounts the startup seeding creates, depending on the profile and what's already in the database.
 */
@ExtendWith(MockitoExtension.class)
class DataInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private SecurityQuestionRepository securityQuestionRepository;

    @Mock
    private MakeRepository makeRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private final MockEnvironment environment = new MockEnvironment();

    private DataInitializer dataInitializer;

    @BeforeEach
    void setUp() {
        this.dataInitializer = new DataInitializer(this.userRepository, this.securityQuestionRepository,
                this.makeRepository, this.customerRepository, this.vehicleRepository, this.passwordEncoder,
                this.environment);
    }

    @Test
    void emptyDatabase_inDev_createsTheAdminAndTheDemoMechanics() {
        this.environment.setActiveProfiles("dev");
        when(this.userRepository.count()).thenReturn(0L);
        when(this.userRepository.existsByRole(Role.ROLE_ADMIN)).thenReturn(false);
        when(this.passwordEncoder.encode(anyString())).thenAnswer(call -> "hash:" + call.getArgument(0));
        // The demo vehicles look up their makes in the catalog.
        when(this.makeRepository.findAll()).thenReturn(DataInitializer.MAKES.stream().map(Make::new).toList());

        this.dataInitializer.run();

        List<User> saved = captureSavedUsers(5);
        assertThat(saved).extracting(User::getUsername)
                .containsExactly("admin", "marko", "stefan", "dejan", "goran");
        assertThat(saved.getFirst().getRole()).isEqualTo(Role.ROLE_ADMIN);
        assertThat(saved.subList(1, 5)).allMatch(user -> user.getRole() == Role.ROLE_MECHANIC);
        assertThat(saved).filteredOn(user -> !user.isActive()).extracting(User::getUsername).containsExactly("goran");
        assertThat(saved).allMatch(user -> user.getPassword().startsWith("hash:"));
    }

    @Test
    void emptyDatabase_outsideDev_createsOnlyTheAdmin() {
        this.environment.setActiveProfiles("test");
        when(this.userRepository.count()).thenReturn(0L);
        when(this.userRepository.existsByRole(Role.ROLE_ADMIN)).thenReturn(false);

        this.dataInitializer.run();

        assertThat(captureSavedUsers(1)).extracting(User::getUsername).containsExactly("admin");
    }

    @Test
    void databaseWithUsers_inDev_addsNothing() {
        this.environment.setActiveProfiles("dev");
        when(this.userRepository.count()).thenReturn(5L);
        when(this.userRepository.existsByRole(Role.ROLE_ADMIN)).thenReturn(true);

        this.dataInitializer.run();

        verify(this.userRepository, never()).save(any());
    }

    @Test
    void databaseWithMechanicsButNoAdmin_createsOnlyTheAdmin() {
        this.environment.setActiveProfiles("dev");
        when(this.userRepository.count()).thenReturn(3L);
        when(this.userRepository.existsByRole(Role.ROLE_ADMIN)).thenReturn(false);

        this.dataInitializer.run();

        assertThat(captureSavedUsers(1)).extracting(User::getRole).containsExactly(Role.ROLE_ADMIN);
    }

    @Test
    void emptyQuestionList_isFilled_evenOutsideDev() {
        this.environment.setActiveProfiles("test");
        when(this.userRepository.existsByRole(Role.ROLE_ADMIN)).thenReturn(true);
        when(this.securityQuestionRepository.count()).thenReturn(0L);

        this.dataInitializer.run();

        verify(this.securityQuestionRepository).saveAll(org.mockito.ArgumentMatchers.<Iterable<SecurityQuestion>>argThat(
                questions -> questions.spliterator().getExactSizeIfKnown() == 10));
    }

    @Test
    void existingQuestionList_isLeftAlone() {
        this.environment.setActiveProfiles("dev");
        when(this.userRepository.count()).thenReturn(5L);
        when(this.userRepository.existsByRole(Role.ROLE_ADMIN)).thenReturn(true);
        when(this.securityQuestionRepository.count()).thenReturn(10L);

        this.dataInitializer.run();

        verify(this.securityQuestionRepository, never()).saveAll(any());
    }

    private List<User> captureSavedUsers(int expectedCount) {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(this.userRepository, times(expectedCount)).save(captor.capture());
        return captor.getAllValues();
    }
}
