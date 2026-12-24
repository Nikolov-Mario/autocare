package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The bookings on a mechanic's own board, for its Претстојни column: which ones are there, in what order, what a card
 * shows, and when a booking leaves the column. The other columns are in {@code WorkOrderBoardApiTest}.
 * <p>
 * Every test has a mechanic of its own, so nothing else is on that board. Phones in this class start with 0714; plates
 * with WU.
 */
class UpcomingBookingsApiTest extends WorkOrderApiTestSupport {

    private static int mechanics;

    private User mechanic;
    private MockHttpSession session;

    @BeforeEach
    void givenANewMechanic() throws Exception {
        String username = "wu.mechanic" + ++mechanics;
        this.session = logInAsMechanic(username, "Механичар Претстоен");
        this.mechanic = this.userRepository.findByUsername(username).orElseThrow();
    }

    @Test
    void theMechanicsOpenBookings_comeFirst_theEarliestOnTop_howeverFarAhead_andAlsoWhenTheirTimeHasPassed()
            throws Exception {
        WorkOrder oldJob = workOrder(car("WU 100"), OPEN, this.mechanic, daysAgo(3));
        WorkOrder newJob = workOrder(car("WU 101"), OPEN, this.mechanic, daysAgo(1));
        WorkOrder yearsAhead = booking(car("WU 102"), inDays(700, 9), this.mechanic);
        WorkOrder tomorrow = booking(car("WU 103"), inDays(1, 9), this.mechanic);
        WorkOrder passed = booking(car("WU 104"), inDays(-40, 9), this.mechanic);
        booking(car("WU 105"), inDays(1, 9), createMechanic("wu.colleague", "Колега Претстоен", PASSWORD));
        booking(car("WU 106"), inDays(1, 9));
        booking(car("WU 107"), inDays(1, 9), adminUser());
        moved(booking(car("WU 108"), inDays(-1, 9), this.mechanic), CANCELLED, now());
        moved(booking(car("WU 109"), inDays(-1, 9), this.mechanic), NO_SHOW, now());

        mine(this.session)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(ids(passed, tomorrow, yearsAhead, newJob, oldJob))))
                .andExpect(jsonPath("$[*].status", contains("BOOKED", "BOOKED", "BOOKED", "OPEN", "OPEN")));
    }

    @Test
    void ofTwoBookingsAtTheSameTime_theOneThatWasBookedFirst_isOnTop() throws Exception {
        WorkOrder bookedFirst = booking(car("WU 110"), inDays(3, 9), this.mechanic);
        WorkOrder bookedSecond = booking(car("WU 111"), inDays(3, 9), this.mechanic);
        WorkOrder earlier = booking(car("WU 112"), inDays(3, 8), this.mechanic);

        mine(this.session).andExpect(jsonPath("$[*].id", contains(ids(earlier, bookedFirst, bookedSecond))));
    }

    @Test
    void aBookingsCard_hasItsTime_andTheSameAsTheOtherCards_withTheCustomersNameAndPhone() throws Exception {
        booking(car("WU 120"), inDays(3, 9), this.mechanic);
        workOrder(car("WU 121"), OPEN, this.mechanic);

        ResultActions board = mine(this.session)
                .andExpect(jsonPath("$[0].scheduledAt").value(inDays(3, 9) + ":00"))
                .andExpect(jsonPath("$[0].plate").value("WU 120"))
                .andExpect(jsonPath("$[0].make").value("Opel"))
                .andExpect(jsonPath("$[0].model").value("Astra"))
                .andExpect(jsonPath("$[0].reason").value(REASON))
                .andExpect(jsonPath("$[0].customer.firstName").value("Уљана"))
                .andExpect(jsonPath("$[0].customer.lastName").value("Претстојна"))
                .andExpect(jsonPath("$[0].customer.phone").value("+38971400001"))
                .andExpect(jsonPath("$[1].plate").value("WU 121"))
                .andExpect(jsonPath("$[1].scheduledAt").isEmpty());

        assertThat(fields(board, "$[0]")).isEqualTo(fields(board, "$[1]"))
                .containsExactlyInAnyOrder("id", "status", "scheduledAt", "plate", "make", "model", "reason",
                        "customer");
        assertThat(fields(board, "$[0].customer")).containsExactlyInAnyOrder("firstName", "lastName", "phone");
    }

    /** It moves to Отворен, on top as the car that came in last, and its card keeps the booked time. */
    @Test
    void whenTheCarArrives_itsCardIsWithTheOpenJobs() throws Exception {
        WorkOrder arriving = booking(car("WU 130"), inDays(1, 9), this.mechanic);
        WorkOrder upcoming = booking(car("WU 131"), inDays(2, 9), this.mechanic);
        WorkOrder job = workOrder(car("WU 132"), OPEN, this.mechanic, daysAgo(1));

        move(this.admin, arriving, BOOKED, OPEN).andExpect(status().isOk());

        mine(this.session)
                .andExpect(jsonPath("$[*].id", contains(ids(upcoming, arriving, job))))
                .andExpect(jsonPath("$[*].status", contains("BOOKED", "OPEN", "OPEN")))
                .andExpect(jsonPath("$[1].scheduledAt").value(inDays(1, 9) + ":00"));
    }

    @Test
    void aBooking_leavesTheBoard_whenItIsCancelled_aNoShow_orGivenToSomeoneElseOrToNobody() throws Exception {
        WorkOrder stays = booking(car("WU 140"), inDays(-1, 9), this.mechanic);
        WorkOrder cancelled = booking(car("WU 141"), inDays(-1, 9), this.mechanic);
        WorkOrder noShow = booking(car("WU 142"), inDays(-1, 9), this.mechanic);
        WorkOrder colleagues = booking(car("WU 143"), inDays(4, 9), this.mechanic);
        WorkOrder nobodys = booking(car("WU 144"), inDays(4, 9), this.mechanic);
        User colleague = createMechanic("wu.takesover", "Презема Претстоен", PASSWORD);

        move(this.admin, cancelled, BOOKED, CANCELLED).andExpect(status().isOk());
        move(this.admin, noShow, BOOKED, NO_SHOW).andExpect(status().isOk());
        assign(this.admin, colleagues, colleague).andExpect(status().isOk());
        assign(this.admin, nobodys, null).andExpect(status().isOk());

        mine(this.session).andExpect(jsonPath("$[*].id", contains(ids(stays))));
        mine(loginAndGetSession("wu.takesover", PASSWORD)).andExpect(jsonPath("$[*].id", contains(ids(colleagues))));
    }

    @Test
    void aBookingThatIsMoved_isInItsNewPlace() throws Exception {
        WorkOrder moved = booking(car("WU 150"), inDays(1, 9), this.mechanic);
        WorkOrder other = booking(car("WU 151"), inDays(2, 9), this.mechanic);

        editBooking(this.admin, moved, inDays(3, 9), REASON).andExpect(status().isOk());

        mine(this.session).andExpect(jsonPath("$[*].id", contains(ids(other, moved))));
    }

    /** The admin has the week calendar for them. */
    @Test
    void theAdminsBoard_neverHasABooking_withOrWithoutItsFilter() throws Exception {
        booking(car("WU 160"), inDays(1, 9), this.mechanic);
        booking(car("WU 161"), inDays(-1, 9));

        for (String filter : new String[]{"", "?mechanicId=" + this.mechanic.getId(), "?unassigned=true"}) {
            this.mockMvc.perform(get("/api/work-orders/board" + filter).param("search", "WU 16").session(this.admin))
                    .andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        }
    }

    @Test
    void theAdminsOwnBoard_hasTheBookingsGivenToTheAdmin() throws Exception {
        WorkOrder own = booking(car("WU 170"), inDays(1, 9), adminUser());
        WorkOrder someoneElses = booking(car("WU 171"), inDays(1, 9), this.mechanic);

        mine(this.admin)
                .andExpect(jsonPath(withId("$[%s].status", own), contains("BOOKED")))
                .andExpect(jsonPath(withId("$[%s]", someoneElses), empty()));
    }

    private Vehicle car(String plate) {
        return vehicle(plate, "Opel", "Astra", 2010, customer("Уљана", "Претстојна", "071 400 001"));
    }
}
