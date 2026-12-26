package mk.ukim.finki.autocare.web.rest;

import com.jayway.jsonpath.JsonPath;
import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.Vehicle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Who may call the customers, vehicles and makes APIs. A mechanic has no customer list and only the plate lookup
 * among the vehicles calls, and no answer a mechanic gets ever carries the owner's details. Without a login every
 * call answers 401; the admin needs the security questions first.
 * <p>
 * Phones in this class start with 079; plates with AC.
 */
class RecordsAccessApiTest extends RecordsApiTestSupport {

    private static final String PASSWORD = "lozinka123";

    /** Owner and note values that must never reach a mechanic. */
    private static final List<String> OWNER_DETAILS = List.of("Тајна", "Сопственичка", "+38979100001", "079 100 001",
            "tajna@mail.mk", "ул. Скриена 7", "Клиентот плаќа во готово", "Тајна бара попуст");

    /** JSON keys that only the admin's customers and vehicles answers have. */
    private static final List<String> OWNER_KEYS = List.of("\"owner\"", "\"ownerId\"", "\"customerId\"",
            "\"firstName\"", "\"lastName\"", "\"phone\"", "\"email\"", "\"address\"", "\"notes\"", "\"vehicles\"");

    private MockHttpSession mechanic;
    private Customer owner;
    private Vehicle car;
    private Vehicle oldCar;

    @BeforeEach
    void givenACustomerWithCars_andAMechanic() throws Exception {
        this.owner = customer("Тајна", "Сопственичка", "079 100 001");
        if (this.owner.getEmail() == null) {
            this.owner.setEmail("tajna@mail.mk");
            this.owner.setAddress("ул. Скриена 7");
            this.owner.setNotes("Клиентот плаќа во готово");
            this.owner = this.customerRepository.save(this.owner);
        }
        this.car = vehicle("AC 100 TS", "Volkswagen", "Golf", 2015, "WVWZZZ1KZFW100001", this.owner, true);
        if (this.car.getNotes() == null) {
            this.car.setNotes("Тајна бара попуст");
            this.car = this.vehicleRepository.save(this.car);
        }
        this.oldCar = inactiveVehicle("AC 101 TS", "Opel", "Astra", 2004, this.owner);

        createMechanic("ac.mechanic", "Механичар Пристап", PASSWORD);
        this.mechanic = loginAndGetSession("ac.mechanic", PASSWORD);
    }

    @Test
    void aMechanic_getsForbiddenOnEveryCustomersCall_andNothingChanges() throws Exception {
        for (MvcResult result : customersCalls(this.mechanic)) {
            assertForbidden(result);
        }

        Customer unchanged = this.customerRepository.findById(this.owner.getId()).orElseThrow();
        assertThat(unchanged.getFirstName()).isEqualTo("Тајна");
        assertThat(unchanged.isActive()).isTrue();
        assertThat(this.customerRepository.findByPhone("+38979100099")).isEmpty();
    }

    @Test
    void aMechanic_getsForbiddenOnEveryVehiclesCall_exceptTheLookup_andNothingChanges() throws Exception {
        for (MvcResult result : vehiclesCallsOtherThanTheLookup(this.mechanic)) {
            assertForbidden(result);
        }

        Vehicle unchanged = this.vehicleRepository.findById(this.car.getId()).orElseThrow();
        assertThat(unchanged.getModel()).isEqualTo("Golf");
        assertThat(unchanged.isActive()).isTrue();
        assertThat(this.vehicleRepository.findByPlateKey("AC199TS")).isEmpty();
    }

    @Test
    void aMechanic_getsTheLookup_andOneVehicleOfIt() throws Exception {
        for (MvcResult result : List.of(
                perform(get("/api/vehicles/lookup").param("plate", "ac100"), this.mechanic),
                perform(get("/api/vehicles/lookup/" + this.car.getId()), this.mechanic))) {
            assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(200);
            assertThat(body(result)).as(describe(result)).contains("AC 100 TS");
        }
    }

    /** The phase's "done when": a mechanic's responses never contain owner fields. */
    @Test
    void aMechanicsResponses_neverContainTheOwnersDetails() throws Exception {
        List<MvcResult> results = new ArrayList<>();
        results.add(perform(get("/api/vehicles/lookup").param("plate", "AC 10"), this.mechanic));
        results.add(perform(get("/api/vehicles/lookup").param("plate", "ac-101-ts").param("includeInactive", "true"),
                this.mechanic));
        results.add(perform(get("/api/vehicles/lookup/" + this.car.getId()), this.mechanic));
        results.add(perform(get("/api/vehicles/lookup").param("plate", ""), this.mechanic));
        results.add(perform(get("/api/makes"), this.mechanic));
        results.add(perform(get("/api/auth/me"), this.mechanic));
        results.addAll(customersCalls(this.mechanic));
        results.addAll(vehiclesCallsOtherThanTheLookup(this.mechanic));

        // The lookups did find the cars, so the check below looks at real answers.
        assertThat(body(results.get(0))).contains("AC 100 TS").doesNotContain("AC 101 TS");
        assertThat(body(results.get(1))).contains("AC 101 TS");
        assertThat(body(results.get(2))).contains("AC 100 TS");
        for (MvcResult result : results) {
            String body = body(result);
            assertThat(body).as(describe(result)).doesNotContain(OWNER_DETAILS).doesNotContain(OWNER_KEYS);
        }
    }

    @Test
    void theAdminsOwnAnswers_doCarryTheOwner_soTheCheckAboveCanFail() throws Exception {
        String list = body(perform(get("/api/vehicles").param("search", "AC 100"), this.admin));
        String detail = body(perform(get("/api/customers/" + this.owner.getId()), this.admin));

        assertThat(list).contains("\"owner\"", "Сопственичка", "+38979100001", "Тајна бара попуст");
        assertThat(detail).contains("tajna@mail.mk", "ул. Скриена 7", "Клиентот плаќа во готово");
    }

    @Test
    void withoutALogin_everyCustomersVehiclesAndMakesCall_answers401() throws Exception {
        List<MvcResult> results = new ArrayList<>();
        results.addAll(customersCalls(null));
        results.addAll(vehiclesCallsOtherThanTheLookup(null));
        results.add(perform(get("/api/vehicles/lookup").param("plate", "ac100"), null));
        results.add(perform(get("/api/vehicles/lookup/" + this.car.getId()), null));
        results.add(perform(get("/api/makes"), null));

        for (MvcResult result : results) {
            assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(401);
            assertThat(code(result)).as(describe(result)).isEqualTo("UNAUTHORIZED");
        }
    }

    @Test
    void theAdmin_withoutSecurityQuestions_getsTheSetupRefusalOnTheseApisToo() throws Exception {
        clearAdminQuestions();
        try {
            MockHttpSession admin = loginAndGetSession(ADMIN, ADMIN_PASSWORD);
            List<MvcResult> results = List.of(
                    perform(get("/api/customers"), admin),
                    perform(get("/api/vehicles"), admin),
                    perform(get("/api/vehicles/lookup").param("plate", "ac100"), admin),
                    perform(get("/api/vehicles/lookup/" + this.car.getId()), admin),
                    perform(get("/api/makes"), admin));

            for (MvcResult result : results) {
                assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(403);
                assertThat(code(result)).as(describe(result)).isEqualTo("SECURITY_QUESTIONS_REQUIRED");
            }
        } finally {
            adminHasSecurityQuestions();
        }
    }

    /** Every customers call, as a mechanic or without a login would try it. */
    private List<MvcResult> customersCalls(MockHttpSession session) throws Exception {
        String id = String.valueOf(this.owner.getId());
        String customer = json("firstName", "Нов", "lastName", "Клиент", "phone", "079 100 099");
        return List.of(
                perform(get("/api/customers"), session),
                perform(get("/api/customers/" + id), session),
                perform(withJson(post("/api/customers/add"), customer), session),
                perform(withJson(put("/api/customers/edit/" + id), customer), session),
                perform(withJson(delete("/api/customers/delete/" + id), ""), session),
                perform(withJson(post("/api/customers/" + id + "/deactivate"), ""), session),
                perform(withJson(post("/api/customers/" + id + "/reactivate"), ""), session));
    }

    /** Every vehicles call but the lookup, and the addresses next to the lookup that aren't it. */
    private List<MvcResult> vehiclesCallsOtherThanTheLookup(MockHttpSession session) throws Exception {
        String id = String.valueOf(this.car.getId());
        Make volkswagen = make("Volkswagen");
        String vehicle = json("ownerId", this.owner.getId(), "plate", "AC 199 TS", "makeId", volkswagen.getId(),
                "model", "Polo", "year", 2020);
        return List.of(
                perform(get("/api/vehicles"), session),
                perform(get("/api/vehicles/" + id), session),
                perform(withJson(post("/api/vehicles/add"), vehicle), session),
                perform(withJson(put("/api/vehicles/edit/" + id), vehicle), session),
                perform(withJson(post("/api/vehicles/" + id + "/change-owner"), json("ownerId", this.owner.getId())),
                        session),
                perform(withJson(delete("/api/vehicles/delete/" + this.oldCar.getId()), ""), session),
                perform(withJson(post("/api/vehicles/" + id + "/deactivate"), ""), session),
                perform(withJson(post("/api/vehicles/" + this.oldCar.getId() + "/reactivate"), ""), session),
                perform(withJson(post("/api/vehicles/lookup"), ""), session),
                perform(get("/api/vehicles/lookup/").param("plate", "ac100"), session),
                perform(withJson(post("/api/vehicles/lookup/" + id), ""), session));
    }

    private MvcResult perform(MockHttpServletRequestBuilder request, MockHttpSession session) throws Exception {
        if (session != null) {
            request.session(session);
        }
        return this.mockMvc.perform(request).andReturn();
    }

    private static void assertForbidden(MvcResult result) throws Exception {
        assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(403);
        assertThat(code(result)).as(describe(result)).isEqualTo("FORBIDDEN");
    }

    private static String code(MvcResult result) throws Exception {
        return JsonPath.read(body(result), "$.code");
    }

    private static String describe(MvcResult result) {
        return result.getRequest().getMethod() + " " + result.getRequest().getRequestURI();
    }
}
