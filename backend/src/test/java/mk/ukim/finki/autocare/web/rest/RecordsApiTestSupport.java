package mk.ukim.finki.autocare.web.rest;

import com.jayway.jsonpath.JsonPath;
import mk.ukim.finki.autocare.model.BaseEntity;
import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.validation.PhoneRules;
import mk.ukim.finki.autocare.model.validation.PlateRules;
import mk.ukim.finki.autocare.repository.CustomerRepository;
import mk.ukim.finki.autocare.repository.MakeRepository;
import mk.ukim.finki.autocare.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Year;
import java.util.List;

/**
 * Shared setup for the customers, vehicles and makes API tests, logged in as the admin.
 * <p>
 * All API test classes share one database, so each test saves the customers and vehicles it needs with its own
 * phones and plates, and narrows a list by searching for them: by a phone prefix ("07510" finds +3897510…)
 * or by a plate prefix. Each test class keeps to its own phone block and plate letters, listed in its comment.
 * The dev demo data isn't loaded.
 */
abstract class RecordsApiTestSupport extends ApiTestSupport {

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    VehicleRepository vehicleRepository;

    @Autowired
    MakeRepository makeRepository;

    @Autowired
    Clock clock;

    MockHttpSession admin;

    @BeforeEach
    void logInAsAdmin() throws Exception {
        this.admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);
    }

    /** An active customer with this phone, written in any accepted form; saved once, found again afterwards. */
    Customer customer(String firstName, String lastName, String phone) {
        String normalized = PhoneRules.normalize(phone);
        return this.customerRepository.findByPhone(normalized)
                .orElseGet(() -> this.customerRepository.save(new Customer(firstName, lastName, normalized)));
    }

    Customer inactiveCustomer(String firstName, String lastName, String phone) {
        Customer customer = customer(firstName, lastName, phone);
        customer.setActive(false);
        return this.customerRepository.save(customer);
    }

    /** A make from the catalog, or a new one when no make has this name. */
    Make make(String name) {
        return this.makeRepository.findFirstByNameIgnoreCase(name)
                .orElseGet(() -> this.makeRepository.save(new Make(name)));
    }

    /** An active vehicle without a VIN; saved once, found again afterwards by its plate. */
    Vehicle vehicle(String plate, String make, String model, int year, Customer owner) {
        return vehicle(plate, make, model, year, null, owner, true);
    }

    Vehicle vehicle(String plate, String make, String model, int year, String vin, Customer owner, boolean active) {
        String normalized = PlateRules.normalize(plate);
        String key = PlateRules.key(normalized);
        return this.vehicleRepository.findByPlateKey(key).orElseGet(() -> {
            Vehicle vehicle = new Vehicle(normalized, key, make(make), model, year, owner);
            vehicle.setVin(vin);
            vehicle.setActive(active);
            return this.vehicleRepository.save(vehicle);
        });
    }

    Vehicle inactiveVehicle(String plate, String make, String model, int year, Customer owner) {
        return vehicle(plate, make, model, year, null, owner, false);
    }

    /** The year after this one, in the shop's time zone: the newest year a vehicle may have. */
    int nextYear() {
        return Year.now(this.clock).getValue() + 1;
    }

    /** The response body, read as UTF-8 so Cyrillic text comes out right. */
    static String body(ResultActions result) throws Exception {
        return body(result.andReturn());
    }

    static String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    /** A value from the response, for example the id of what was just added. */
    static <T> T read(ResultActions result, String path) throws Exception {
        return JsonPath.read(body(result), path);
    }

    /** Ids as they come back in JSON (small numbers are read as int), for comparing whole lists of ids. */
    static Integer[] ids(BaseEntity... entities) {
        return List.of(entities).stream().map(entity -> entity.getId().intValue()).toArray(Integer[]::new);
    }

    /** "%s" filled with the id: a JSON path that picks this record out of a list. */
    static String withId(String path, BaseEntity entity) {
        return path.formatted("?(@.id == " + entity.getId() + ")");
    }
}
