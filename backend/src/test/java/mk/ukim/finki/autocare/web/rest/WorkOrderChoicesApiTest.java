package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The two lists the work order forms choose from: the vehicles that may come in, with the ones already in the shop
 * marked, and the people a work order can be given to.
 * <p>
 * Phones in this class start with 0744; plates with WC.
 */
class WorkOrderChoicesApiTest extends WorkOrderApiTestSupport {

    @Test
    void theVehicles_areTheActiveOnesOfActiveCustomers() throws Exception {
        Customer active = customer("Методи", "Изборен", "074 400 001");
        Vehicle mayComeIn = car("WC 100", active);
        inactiveVehicle("WC 101", "Opel", "Astra", 2010, active);
        car("WC 102", inactiveCustomer("Методи", "Неактивен", "074 400 002"));

        ResultActions list = vehicles("WC 10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(ids(mayComeIn))))
                .andExpect(jsonPath("$.content[0].plate").value("WC 100"))
                .andExpect(jsonPath("$.content[0].make").value("Opel"))
                .andExpect(jsonPath("$.content[0].model").value("Astra"))
                .andExpect(jsonPath("$.content[0].year").value(2010))
                .andExpect(jsonPath("$.content[0].owner.id").value(active.getId()))
                .andExpect(jsonPath("$.content[0].owner.lastName").value("Изборен"))
                .andExpect(jsonPath("$.content[0].inShop").value(false));

        assertThat(fields(list, "$.content[0]"))
                .containsExactlyInAnyOrder("id", "plate", "make", "model", "year", "owner", "inShop");
    }

    @Test
    void aCarInTheShop_isInTheList_marked_andAnEarlierVisitOrABookingDoesNotMarkIt() throws Exception {
        Customer owner = customer("Методи", "Изборен", "074 400 001");
        for (WorkOrderStatus status : WorkOrderStatus.values()) {
            workOrder(car("WC 11" + status.ordinal(), owner), status);
        }
        // A finished visit next to an unfinished one: still in the shop, and still once in the list.
        Vehicle back = car("WC 119", owner);
        workOrder(back, WorkOrderStatus.COMPLETED);
        workOrder(back, WorkOrderStatus.OPEN);

        ResultActions list = vehicles("WC 11").andExpect(jsonPath("$.page.totalElements").value(8));

        for (WorkOrderStatus status : WorkOrderStatus.values()) {
            List<Boolean> inShop = read(list, "$.content[?(@.plate == 'WC 11%d')].inShop".formatted(status.ordinal()));
            assertThat(inShop).as(status.name()).containsExactly(WorkOrderStatus.IN_SHOP.contains(status));
        }
        list.andExpect(jsonPath(withId("$.content[%s].inShop", back)).value(true));
    }

    @Test
    void theSearch_isByThePlateOrTheOwnersName_asOnTheVehiclesList() throws Exception {
        Vehicle first = car("WC 120 QA", customer("Методи", "Пребаруван", "074 400 003"));
        Vehicle second = car("WC 121 QA", customer("Методи", "Пребаруван", "074 400 003"));

        for (String text : new String[]{"wc120", "120-qa", "WC 120"}) {
            vehicles(text).andExpect(jsonPath("$.content[*].id", contains(ids(first))));
        }
        for (String text : new String[]{"пребаруван", "Методи Пребар", "Пребаруван  Методи"}) {
            vehicles(text).andExpect(jsonPath("$.content[*].id", containsInAnyOrder(ids(first, second))));
        }
        for (String text : new String[]{"%", "_", "WC_120"}) {
            vehicles(text).andExpect(jsonPath("$.content", empty()));
        }
    }

    @Test
    void theVehicles_come20PerPage_sortedByPlateIgnoringSpacesAndDashes() throws Exception {
        Customer owner = customer("Методи", "Изборен", "074 400 001");
        List<Vehicle> cars = IntStream.rangeClosed(1, 21)
                .mapToObj(i -> car((i % 2 == 0 ? "WCP-%02d" : "WC P %02d").formatted(i), owner)).toList();

        vehicles("WCP")
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.totalElements").value(21))
                .andExpect(jsonPath("$.content[*].id", contains(ids(cars.subList(0, 20).toArray(Vehicle[]::new)))));
        this.mockMvc.perform(get("/api/vehicles/for-work-order").param("search", "WCP").param("page", "1")
                        .session(this.admin))
                .andExpect(jsonPath("$.content[*].id", contains(ids(cars.get(20)))));
    }

    @Test
    void withoutASearch_theFirstPageComes_andAnySortIsRefused() throws Exception {
        car("WC 130", customer("Методи", "Изборен", "074 400 001"));

        this.mockMvc.perform(get("/api/vehicles/for-work-order").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isNotEmpty());
        this.mockMvc.perform(get("/api/vehicles/for-work-order").param("sort", "plate").session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SORT_NOT_SUPPORTED"));
    }

    @Test
    void thePeople_areTheAdminFirst_thenTheActiveMechanicsByName() throws Exception {
        User second = createMechanic("wc.second", "Борис Изборен", PASSWORD);
        User first = createMechanic("wc.first", "Аце Изборен", PASSWORD);
        User left = createMechanic("wc.left", "Аце Замина", PASSWORD);
        act("users", left, "deactivate").andExpect(status().isOk());

        ResultActions people = this.mockMvc.perform(get("/api/users/assignable").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(adminUser().getId()))
                .andExpect(jsonPath("$[0].name").value(adminUser().getName()));

        List<Integer> ids = read(people, "$[*].id");
        assertThat(ids).containsSubsequence(ids(first, second)).doesNotContain(ids(left)).doesNotHaveDuplicates();
        assertThat(fields(people, "$[0]")).containsExactlyInAnyOrder("id", "name");

        act("users", left, "reactivate").andExpect(status().isOk());
        this.mockMvc.perform(get("/api/users/assignable").session(this.admin))
                .andExpect(jsonPath(withId("$[%s].name", left)).value("Аце Замина"));
    }

    private ResultActions vehicles(String search) throws Exception {
        return this.mockMvc.perform(get("/api/vehicles/for-work-order").param("search", search).session(this.admin));
    }

    private Vehicle car(String plate, Customer owner) {
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }
}
