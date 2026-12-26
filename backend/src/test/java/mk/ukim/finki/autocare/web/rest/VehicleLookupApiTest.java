package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.enumerations.FuelType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The plate lookup, {@code GET /api/vehicles/lookup}: the admin and mechanics get the same answer, without owner
 * fields or notes; part of the plate, ignoring spaces, dashes and case; active vehicles unless asked for the inactive
 * ones; 20 per page, always by plate. One vehicle of it, {@code GET /api/vehicles/lookup/{id}}, has the same fields.
 * <p>
 * Phones in this class start with 077; plates are SK 1234 AB, BT 5555 CD, and plates starting with L.
 */
class VehicleLookupApiTest extends RecordsApiTestSupport {

    private static final String PASSWORD = "lozinka123";

    private MockHttpSession mechanic;
    private Customer ana;
    private Vehicle golf;

    @BeforeEach
    void givenAnasGolf_andAMechanic() throws Exception {
        this.ana = customer("Ана", "Лукаповска", "077 100 001");
        this.golf = vehicle("SK 1234 AB", "Volkswagen", "Golf", 2015, "WVWZZZ1KZFW123456", this.ana, true);
        if (this.golf.getNotes() == null) {
            this.golf.setFuelType(FuelType.PETROL);
            this.golf.setNotes("Сопственичката Ана бара попуст");
            this.golf = this.vehicleRepository.save(this.golf);
        }
        createMechanic("lk.mechanic", "Механичар Лукап", PASSWORD);
        this.mechanic = loginAndGetSession("lk.mechanic", PASSWORD);
    }

    @Test
    void theAdminAndAMechanic_bothGetIt_withTheSameAnswer() throws Exception {
        String forMechanic = body(lookup(this.mechanic, "sk1234").andExpect(status().isOk()));
        String forAdmin = body(lookup(this.admin, "sk1234").andExpect(status().isOk()));

        assertThat(forAdmin).isEqualTo(forMechanic);
        assertThat(forMechanic).contains("SK 1234 AB");
    }

    @Test
    void eachResult_hasTheVehiclesOwnFields_withoutOwnerOrNotes() throws Exception {
        ResultActions result = lookup(this.mechanic, "SK 1234 AB")
                .andExpect(jsonPath("$.content[0].id").value(this.golf.getId()))
                .andExpect(jsonPath("$.content[0].plate").value("SK 1234 AB"))
                .andExpect(jsonPath("$.content[0].make").value("Volkswagen"))
                .andExpect(jsonPath("$.content[0].model").value("Golf"))
                .andExpect(jsonPath("$.content[0].year").value(2015))
                .andExpect(jsonPath("$.content[0].vin").value("WVWZZZ1KZFW123456"))
                .andExpect(jsonPath("$.content[0].fuelType").value("PETROL"))
                .andExpect(jsonPath("$.content[0].active").value(true));

        Map<String, Object> first = read(result, "$.content[0]");
        assertThat(first).containsOnlyKeys("id", "plate", "make", "model", "year", "vin", "fuelType", "active");
        assertThat(body(result)).doesNotContain("Ана", "Лукаповска", "+38977100001", "попуст");
    }

    @Test
    void aPlate_isFound_ignoringSpacesDashesAndCase() throws Exception {
        for (String text : new String[]{"sk1234", "SK 1234", "1234-ab", "Sk-12 34-aB"}) {
            lookup(this.mechanic, text)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath(withId("$.content[%s].plate", this.golf)).value("SK 1234 AB"));
        }
    }

    @Test
    void cyrillicLetters_areNotReadAsLatin_andFindNothing() throws Exception {
        for (String text : new String[]{"ск1234", "СК 1234 АБ", "1234-аб"}) {
            lookup(this.mechanic, text).andExpect(jsonPath("$.page.totalElements").value(0));
        }
    }

    @Test
    void percentUnderscoreAndExclamation_areMatchedAsTyped() throws Exception {
        for (String text : new String[]{"%", "_", "!", "sk%34", "sk_234", "1234!", "SK1234AB!"}) {
            lookup(this.mechanic, text)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page.totalElements").value(0));
        }
    }

    @Test
    void anyOtherCharacter_isMatchedAsTyped_soADotFindsNothing() throws Exception {
        lookup(this.mechanic, "SK.1234").andExpect(jsonPath("$.page.totalElements").value(0));
        lookup(this.mechanic, "SK/1234").andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void theOwnersName_findsNothing_becauseOnlyThePlateIsSearched() throws Exception {
        vehicle("LHB 300", "Audi", "A6", 2018, customer("Hans", "Bauer", "077 110 001"));

        lookup(this.mechanic, "Bauer").andExpect(jsonPath("$.page.totalElements").value(0));
        lookup(this.mechanic, "Hans Bauer").andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void anInactiveVehicle_comesOnlyWithTheSwitch_markedInactive() throws Exception {
        Vehicle astra = inactiveVehicle("BT 5555 CD", "Opel", "Astra", 2006,
                inactiveCustomer("Игор", "Лукапов", "077 120 001"));

        lookup(this.mechanic, "bt5555").andExpect(jsonPath("$.page.totalElements").value(0));
        this.mockMvc.perform(get("/api/vehicles/lookup").param("plate", "bt5555").param("includeInactive", "true")
                        .session(this.mechanic))
                .andExpect(jsonPath("$.content[*].id", contains(ids(astra))))
                .andExpect(jsonPath("$.content[0].active").value(false));
    }

    @Test
    void anInactiveCustomersActiveCar_isFoundAsUsual() throws Exception {
        Vehicle car = vehicle("LIO 7070", "Fiat", "Punto", 2009, inactiveCustomer("Зоран", "Лукапов", "077 130 001"));

        lookup(this.mechanic, "lio7070")
                .andExpect(jsonPath("$.content[*].id", contains(ids(car))))
                .andExpect(jsonPath("$.content[0].active").value(true));
    }

    @Test
    void results_come20PerPage_sortedByPlateIgnoringSpacesAndDashes() throws Exception {
        Customer owner = customer("Возен", "Паркиран", "077 140 001");
        for (int number = 120; number >= 100; number--) {
            vehicle((number % 2 == 0 ? "LP %d" : "LP-%d").formatted(number), "Fiat", "Panda", 2010, owner);
        }

        lookup(this.mechanic, "LP")
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(21))
                .andExpect(jsonPath("$.page.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(20))
                .andExpect(jsonPath("$.content[0].plate").value("LP 100"))
                .andExpect(jsonPath("$.content[1].plate").value("LP-101"))
                .andExpect(jsonPath("$.content[19].plate").value("LP-119"));
        this.mockMvc.perform(get("/api/vehicles/lookup").param("plate", "LP").param("page", "1").session(this.mechanic))
                .andExpect(jsonPath("$.content[*].plate", contains("LP 120")));
    }

    @Test
    void oneCharacter_isEnough_andFindsEveryActivePlateWithIt() throws Exception {
        vehicle("LFV 5", "Fiat", "Panda", 2010, customer("Пет", "Петица", "077 150 001"));
        inactiveVehicle("LFV 55", "Fiat", "Panda", 2010, customer("Пет", "Петица", "077 150 001"));
        long withA5 =this.vehicleRepository.findAll().stream()
                .filter(vehicle -> vehicle.isActive() && vehicle.getPlateKey().contains("5"))
                .count();

        lookup(this.mechanic, "5").andExpect(jsonPath("$.page.totalElements").value(withA5));
        assertThat(withA5).isPositive();
    }

    @Test
    void anEmptyOrDashesOnlyOrMissingText_givesAnEmptyPage_withoutAnError() throws Exception {
        for (String text : new String[]{"", "   ", " - - "}) {
            lookup(this.mechanic, text)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.page.totalElements").value(0));
        }
        this.mockMvc.perform(get("/api/vehicles/lookup").session(this.mechanic))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    void anySort_isRefused_becauseTheOrderIsAlwaysByPlate() throws Exception {
        for (String sort : List.of("plate", "year,desc", "make")) {
            this.mockMvc.perform(get("/api/vehicles/lookup").param("plate", "sk").param("sort", sort)
                            .session(this.mechanic))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SORT_NOT_SUPPORTED"));
        }
    }

    @Test
    void oneVehicle_isTheSameAsInTheResults_forTheAdminAndAMechanic() throws Exception {
        Map<String, Object> inTheResults = read(lookup(this.mechanic, "SK 1234 AB"), "$.content[0]");

        for (MockHttpSession session : List.of(this.mechanic, this.admin)) {
            ResultActions result = lookupOne(session, this.golf.getId()).andExpect(status().isOk());

            Map<String, Object> vehicle = read(result, "$");
            assertThat(vehicle).isEqualTo(inTheResults);
            assertThat(body(result)).doesNotContain("Ана", "Лукаповска", "+38977100001", "попуст");
        }
    }

    @Test
    void oneVehicle_canBeDeactivated_andIsMarked() throws Exception {
        Vehicle corsa = inactiveVehicle("LDE 8080", "Opel", "Corsa", 2004, this.ana);

        lookupOne(this.mechanic, corsa.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plate").value("LDE 8080"))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void aVehicleThatDoesNotExist_isNotFound() throws Exception {
        lookupOne(this.mechanic, 999_999L)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("VEHICLE_NOT_FOUND"));
    }

    private ResultActions lookupOne(MockHttpSession session, Long id) throws Exception {
        return this.mockMvc.perform(get("/api/vehicles/lookup/" + id).session(session));
    }

    private ResultActions lookup(MockHttpSession session, String plate) throws Exception {
        return this.mockMvc.perform(get("/api/vehicles/lookup").param("plate", plate).session(session));
    }
}
