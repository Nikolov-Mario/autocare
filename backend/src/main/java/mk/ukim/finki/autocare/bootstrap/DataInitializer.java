package mk.ukim.finki.autocare.bootstrap;

import lombok.extern.slf4j.Slf4j;
import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.SecurityQuestion;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.MakeRepository;
import mk.ukim.finki.autocare.repository.PartLineRepository;
import mk.ukim.finki.autocare.repository.SecurityQuestionRepository;
import mk.ukim.finki.autocare.repository.UserRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderStatusChangeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Runs at every startup.
 * <ul>
 *   <li>Always: makes sure the one admin account exists. It is never created twice.</li>
 *   <li>Always: fills the preset list of security questions when it is empty.</li>
 *   <li>Always: fills the car make catalog when it is empty. A catalog with any makes in it is left alone,
 *       so the admin's own changes stay.</li>
 *   <li>With the {@code dev} profile, on an empty database only: adds the demo mechanics, the demo customers,
 *       their vehicles and the vehicles' work orders.
 *       A database that already has users is left alone, so nothing typed in the app is overwritten.</li>
 * </ul>
 * The demo logins are listed in the root README.md.
 */
@Slf4j
@Component
@Order(DataInitializer.ORDER)
public class DataInitializer implements CommandLineRunner {

    /** Runs before the other startup runners, so the admin account and the fixed data are there for them. */
    static final int ORDER = 0;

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

    /** The preset list the admin picks two recovery questions from. */
    static final List<String> SECURITY_QUESTIONS = List.of(
            "Како се викаше вашето прво милениче?",
            "Во кој град сте родени?",
            "Кое е моминското презиме на вашата мајка?",
            "Како се викаше вашето основно училиште?",
            "Која беше марката на вашиот прв автомобил?",
            "Како се викаше вашиот најдобар пријател од детството?",
            "Во која улица живеевте како дете?",
            "Како се викаше вашиот прв работодавач?",
            "Како се викаше вашата прва учителка или прв учител?",
            "Во кој град се запознаа вашите родители?");

    /** The car make catalog the app starts with, in the brands' own spelling. The admin can change it later. */
    static final List<String> MAKES = List.of(
            "Alfa Romeo", "Audi", "BMW", "Chevrolet", "Citroën", "Dacia", "Fiat", "Ford", "Honda", "Hyundai",
            "Jeep", "Kia", "Land Rover", "Lexus", "Mazda", "Mercedes-Benz", "Mini", "Mitsubishi", "Nissan",
            "Opel", "Peugeot", "Porsche", "Renault", "Seat", "Škoda", "Suzuki", "Tesla", "Toyota", "Volkswagen",
            "Volvo", "Zastava");

    private final UserRepository userRepository;
    private final SecurityQuestionRepository securityQuestionRepository;
    private final MakeRepository makeRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final WorkOrderRepository workOrderRepository;
    private final PartLineRepository partLineRepository;
    private final WorkOrderStatusChangeRepository statusChangeRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;
    private final Clock clock;

    public DataInitializer(UserRepository userRepository, SecurityQuestionRepository securityQuestionRepository,
                           MakeRepository makeRepository, CustomerRepository customerRepository,
                           VehicleRepository vehicleRepository, WorkOrderRepository workOrderRepository,
                           PartLineRepository partLineRepository,
                           WorkOrderStatusChangeRepository statusChangeRepository, PasswordEncoder passwordEncoder,
                           Environment environment, Clock clock) {
        this.userRepository = userRepository;
        this.securityQuestionRepository = securityQuestionRepository;
        this.makeRepository = makeRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.workOrderRepository = workOrderRepository;
        this.partLineRepository = partLineRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        boolean emptyDatabase = this.userRepository.count() == 0;

        ensureAdminExists();
        ensureSecurityQuestionsExist();
        ensureMakesExist();

        if (emptyDatabase && this.environment.matchesProfiles("dev")) {
            addDemoMechanics();
            addDemoCustomersVehiclesAndWorkOrders();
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

    private void ensureSecurityQuestionsExist() {
        if (this.securityQuestionRepository.count() > 0) {
            return;
        }
        this.securityQuestionRepository.saveAll(SECURITY_QUESTIONS.stream().map(SecurityQuestion::new).toList());
        log.info("Added {} security questions", SECURITY_QUESTIONS.size());
    }

    private void ensureMakesExist() {
        if (this.makeRepository.count() > 0) {
            return;
        }
        this.makeRepository.saveAll(MAKES.stream().map(Make::new).toList());
        log.info("Added {} car makes", MAKES.size());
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

    /**
     * The demo vehicles name their owners by phone and their makes by name, and the demo work orders name their
     * vehicles by plate, all from the lists just saved.
     */
    private void addDemoCustomersVehiclesAndWorkOrders() {
        List<Customer> customers = DemoCustomers.ALL.stream().map(DemoCustomers.DemoCustomer::toCustomer).toList();
        this.customerRepository.saveAll(customers);
        log.info("Added {} demo customers", customers.size());

        Map<String, Customer> customersByPhone = customers.stream()
                .collect(Collectors.toMap(Customer::getPhone, Function.identity()));
        Map<String, Make> makesByName = this.makeRepository.findAll().stream()
                .collect(Collectors.toMap(Make::getName, Function.identity()));
        List<Vehicle> vehicles = DemoVehicles.ALL.stream()
                .map(demo -> demo.toVehicle(makesByName, customersByPhone))
                .toList();
        this.vehicleRepository.saveAll(vehicles);
        log.info("Added {} demo vehicles", vehicles.size());

        addDemoWorkOrders(vehicles, customersByPhone);
    }

    private void addDemoWorkOrders(List<Vehicle> vehicles, Map<String, Customer> customersByPhone) {
        Map<String, Vehicle> vehiclesByPlate = vehicles.stream()
                .collect(Collectors.toMap(Vehicle::getPlate, Function.identity()));
        Map<String, User> usersByUsername = this.userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getUsername, Function.identity()));
        DemoTimeline timeline = new DemoTimeline(this.clock);

        for (DemoWorkOrder demo : DemoWorkOrders.ALL) {
            WorkOrder workOrder = demo.toWorkOrder(vehiclesByPlate, customersByPhone, usersByUsername, timeline);
            this.workOrderRepository.save(workOrder);
            this.partLineRepository.saveAll(demo.toParts(workOrder));
            this.statusChangeRepository.saveAll(demo.toStatusLog(workOrder, usersByUsername, timeline));
        }
        log.info("Added {} demo work orders", DemoWorkOrders.ALL.size());
    }
}
