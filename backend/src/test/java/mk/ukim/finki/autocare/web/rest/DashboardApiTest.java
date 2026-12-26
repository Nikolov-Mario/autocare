package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The admin's dashboard: today's bookings, the older ones nobody has marked, and how many cars are in the shop. Which
 * day is today is in {@code DashboardServiceTest}; who may see it is in {@code WorkOrderAccessApiTest}.
 * <p>
 * The dashboard shows the whole shop, and all tests share one database. So each test here looks only at the rows of its
 * own plates, and at how much the numbers change. Phones in this class start with 0716; plates with WG.
 */
class DashboardApiTest extends WorkOrderApiTestSupport {

    private static final String TODAYS = "todaysBookings";
    private static final String UNMARKED = "unmarkedBookings";

    @Test
    void todaysBookings_areTheOnesBookedFrom0000To2359_theEarliestFirst() throws Exception {
        booking(car("WG 100"), inDays(1, 0));
        booking(car("WG 101"), lastMinuteOf(0));
        booking(car("WG 102"), inDays(0, 9));
        booking(car("WG 103"), inDays(0, 9));
        booking(car("WG 104"), inDays(0, 0));
        booking(car("WG 105"), lastMinuteOf(-1));

        assertThat(rows(dashboard(), TODAYS, "WG 10")).extracting("plate")
                .as("of two at the same time, the one that was booked first is first")
                .containsExactly("WG 104", "WG 102", "WG 103", "WG 101");
    }

    /** It goes by the booked day, not by the day the car came. */
    @Test
    void todaysBookings_areThere_whateverBecameOfThem_butNotAWalkIn_orACarBookedForAnotherDay() throws Exception {
        booking(car("WG 110"), inDays(0, 8));
        moved(booking(car("WG 111"), inDays(0, 9)), OPEN, now());
        arrivedAndThen(booking(car("WG 112"), inDays(0, 10)), daysAgo(1), IN_PROGRESS);
        arrivedAndThen(booking(car("WG 113"), inDays(0, 11)), daysAgo(2), IN_PROGRESS, WAITING_FOR_PARTS);
        arrivedAndThen(booking(car("WG 114"), inDays(0, 12)), daysAgo(3), IN_PROGRESS, COMPLETED);
        moved(booking(car("WG 115"), inDays(0, 13)), CANCELLED, daysAgo(4));
        moved(booking(car("WG 116"), inDays(0, 14)), NO_SHOW, now());
        workOrder(car("WG 117"), OPEN, null, now());
        moved(booking(car("WG 118"), inDays(1, 9)), OPEN, now());
        moved(booking(car("WG 119"), inDays(-1, 9)), OPEN, now());

        ResultActions dashboard = dashboard();

        assertThat(rows(dashboard, TODAYS, "WG 11")).extracting("plate").containsExactly("WG 110", "WG 111",
                "WG 112", "WG 113", "WG 114", "WG 115", "WG 116");
        assertThat(rows(dashboard, TODAYS, "WG 11")).extracting("status").containsExactly("BOOKED", "OPEN",
                "IN_PROGRESS", "WAITING_FOR_PARTS", "COMPLETED", "CANCELLED", "NO_SHOW");
        assertThat(rows(dashboard, UNMARKED, "WG 11")).isEmpty();
    }

    /** One for today is never here, not even one for midnight, whose time has passed whenever the tests run. */
    @Test
    void unmarkedBookings_areTheOnesFromEarlierDaysThatAreStillBooked_theOldestFirst_howeverOld() throws Exception {
        booking(car("WG 120"), inDays(1, 9));
        booking(car("WG 121"), inDays(0, 0));
        booking(car("WG 122"), lastMinuteOf(-1));
        booking(car("WG 123"), inDays(-1, 15));
        booking(car("WG 124"), inDays(-1, 15));
        booking(car("WG 125"), inDays(-800, 9));
        LocalDateTime yesterday = inDays(-1, 9);
        moved(booking(car("WG 126"), yesterday), OPEN, now());
        arrivedAndThen(booking(car("WG 127"), yesterday), daysAgo(1), IN_PROGRESS, COMPLETED);
        moved(booking(car("WG 128"), yesterday), CANCELLED, now());
        moved(booking(car("WG 129"), yesterday), NO_SHOW, now());

        ResultActions dashboard = dashboard();

        assertThat(rows(dashboard, UNMARKED, "WG 12")).extracting("plate")
                .as("of two at the same time, the one that was booked first is first")
                .containsExactly("WG 125", "WG 123", "WG 124", "WG 122");
        assertThat(rows(dashboard, UNMARKED, "WG 12")).extracting("status").containsOnly("BOOKED");
        assertThat(rows(dashboard, TODAYS, "WG 12")).extracting("plate").containsExactly("WG 121");
    }

    @Test
    void anUnmarkedBooking_leavesTheList_onceItIsMarked_orHasANewTime() throws Exception {
        booking(car("WG 130"), inDays(-1, 9));
        WorkOrder arrives = booking(car("WG 131"), inDays(-1, 10));
        WorkOrder cancelled = booking(car("WG 132"), inDays(-1, 11));
        WorkOrder noShow = booking(car("WG 133"), inDays(-1, 12));
        WorkOrder movedToALaterDay = booking(car("WG 134"), inDays(-1, 13));
        assertThat(rows(dashboard(), UNMARKED, "WG 13")).hasSize(5);

        move(this.admin, arrives, BOOKED, OPEN).andExpect(status().isOk());
        move(this.admin, cancelled, BOOKED, CANCELLED).andExpect(status().isOk());
        move(this.admin, noShow, BOOKED, NO_SHOW).andExpect(status().isOk());
        editBooking(this.admin, movedToALaterDay, inDays(2, 9), REASON).andExpect(status().isOk());

        ResultActions dashboard = dashboard();
        assertThat(rows(dashboard, UNMARKED, "WG 13")).extracting("plate").containsExactly("WG 130");
        assertThat(rows(dashboard, TODAYS, "WG 13")).isEmpty();
    }

    @Test
    void aBookingForToday_staysInTodaysList_whenItsCarArrives_andIsCountedInTheShop() throws Exception {
        WorkOrder booking = booking(car("WG 140"), inDays(0, 9));
        ResultActions before = dashboard();

        move(this.admin, booking, BOOKED, OPEN).andExpect(status().isOk());

        ResultActions after = dashboard();
        assertThat(rows(after, TODAYS, "WG 140")).extracting("status").containsExactly("OPEN");
        assertThat(inShop(after, "OPEN")).isEqualTo(inShop(before, "OPEN") + 1);
        assertThat(unassigned(after)).isEqualTo(unassigned(before) + 1);
    }

    /** Both lists, with and without a mechanic. The customer's phone is on the booking's page. */
    @Test
    void aRow_isTheSameAsTheBookingsEntryInTheWeekCalendar_withoutThePhone() throws Exception {
        User mechanic = createMechanic("wg.mechanic", "Механичар Таблов", PASSWORD);
        String longReason = "Чука напред лево. ".repeat(27).strip();
        WorkOrder todays = booking(car("WG 150"), inDays(0, 9), mechanic, longReason);
        booking(car("WG 151"), inDays(0, 10));
        booking(car("WG 152"), inDays(-1, 9), mechanic);
        booking(car("WG 153"), inDays(-1, 10));

        ResultActions dashboard = dashboard();

        assertThat(rows(dashboard, TODAYS, "WG 15")).hasSize(2).isEqualTo(calendarsEntries(0, "WG 15"));
        assertThat(rows(dashboard, UNMARKED, "WG 15")).hasSize(2).isEqualTo(calendarsEntries(-1, "WG 15"));
        Map<String, Object> row = rows(dashboard, TODAYS, "WG 150").getFirst();
        assertThat(row).containsOnly(
                Map.entry("id", todays.getId().intValue()),
                Map.entry("status", "BOOKED"),
                Map.entry("scheduledAt", inDays(0, 9) + ":00"),
                Map.entry("plate", "WG 150"),
                Map.entry("make", "Opel"),
                Map.entry("model", "Astra"),
                Map.entry("reason", longReason),
                Map.entry("customer", Map.of("firstName", "Тања", "lastName", "Таблова")),
                Map.entry("mechanic", Map.of("id", mechanic.getId().intValue(), "name", "Механичар Таблов")));
        assertThat(rows(dashboard, TODAYS, "WG 151").getFirst()).containsEntry("mechanic", null);
        assertThat(body(dashboard)).doesNotContain("\"phone\"", "+38971600001");
    }

    @Test
    void theAnswer_hasTheTwoLists_theThreeStatusesInTheBoardsOrder_andTheUnassignedNumber() throws Exception {
        ResultActions dashboard = dashboard();

        assertThat(fields(dashboard, "$"))
                .containsExactlyInAnyOrder("todaysBookings", "unmarkedBookings", "inShop", "unassigned");
        assertThat(fields(dashboard, "$.inShop")).containsExactly("OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS");
    }

    /** The job was finished today and the car then sold: the row still has the customer who booked it. */
    @Test
    void theCustomer_isTheOneTheBookingWasMadeFor_notTheCarsNewOwner() throws Exception {
        Vehicle car = car("WG 160");
        arrivedAndThen(booking(car, inDays(0, 9)), daysAgo(1), IN_PROGRESS, COMPLETED);
        changeOwner(car, customer("Купувач", "Таблов", "071 600 002")).andExpect(status().isOk());

        assertThat(rows(dashboard(), TODAYS, "WG 160")).extracting("customer")
                .containsExactly(Map.of("firstName", "Тања", "lastName", "Таблова"));
    }

    /** Bookings and finished jobs aren't in the shop, so they don't count, also when they have no mechanic. */
    @Test
    void theNumbers_countTheWorkOrdersInTheShop_andTheUnassignedAmongThem() throws Exception {
        User mechanic = createMechanic("wg.mechanic", "Механичар Таблов", PASSWORD);
        ResultActions before = dashboard();

        workOrder(car("WG 170"), OPEN);
        workOrder(car("WG 171"), OPEN, mechanic);
        workOrder(car("WG 172"), OPEN, adminUser());
        workOrder(car("WG 173"), IN_PROGRESS);
        workOrder(car("WG 174"), IN_PROGRESS, mechanic);
        workOrder(car("WG 175"), WAITING_FOR_PARTS);
        // An old job of the first car, reopened next to its new one: the car counts twice.
        workOrder(car("WG 170"), IN_PROGRESS);
        booking(car("WG 176"), inDays(0, 9));
        booking(car("WG 176"), inDays(3, 9));
        booking(car("WG 176"), inDays(-3, 9));
        workOrder(car("WG 177"), COMPLETED);
        workOrder(car("WG 177"), CANCELLED);
        workOrder(car("WG 177"), NO_SHOW);

        ResultActions after = dashboard();
        assertThat(inShop(after, "OPEN")).isEqualTo(inShop(before, "OPEN") + 3);
        assertThat(inShop(after, "IN_PROGRESS")).isEqualTo(inShop(before, "IN_PROGRESS") + 3);
        assertThat(inShop(after, "WAITING_FOR_PARTS")).isEqualTo(inShop(before, "WAITING_FOR_PARTS") + 1);
        assertThat(unassigned(after)).isEqualTo(unassigned(before) + 4);
    }

    /** A click on the unassigned number opens the board with that filter, so it has to have as many cards. */
    @Test
    void theNumbers_areTheSameAsTheCardsOnTheBoard_withAndWithoutItsUnassignedFilter() throws Exception {
        User mechanic = createMechanic("wg.mechanic", "Механичар Таблов", PASSWORD);
        workOrder(car("WG 180"), OPEN);
        workOrder(car("WG 181"), IN_PROGRESS, mechanic);
        workOrder(car("WG 182"), WAITING_FOR_PARTS);
        workOrder(car("WG 183"), COMPLETED, mechanic, now());

        ResultActions dashboard = dashboard();

        List<String> cards = read(board(""), "$[*].status");
        for (String status : List.of("OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS")) {
            assertThat(cards).as(status).filteredOn(status::equals).hasSize(inShop(dashboard, status)).isNotEmpty();
        }
        List<String> unassignedCards = read(board("?unassigned=true"), "$[*].status");
        assertThat(unassignedCards).hasSize(unassigned(dashboard)).isNotEmpty();
    }

    private ResultActions dashboard() throws Exception {
        return this.mockMvc.perform(get("/api/dashboard").session(this.admin)).andExpect(status().isOk());
    }

    private ResultActions board(String filter) throws Exception {
        return this.mockMvc.perform(get("/api/work-orders/board" + filter).session(this.admin));
    }

    /** The list's rows whose plate starts with this, in the list's order. */
    private static List<Map<String, Object>> rows(ResultActions dashboard, String list, String plates)
            throws Exception {
        return withPlates(read(dashboard, "$." + list), plates);
    }

    /** What the week calendar shows on this day. */
    private List<Map<String, Object>> calendarsEntries(int daysFromToday, String plates) throws Exception {
        LocalDate day = inDays(daysFromToday, 0).toLocalDate();
        List<Map<String, Object>> week = read(this.mockMvc.perform(get("/api/work-orders/bookings")
                .param("week", day.toString()).session(this.admin)), "$");
        return withPlates(week, plates).stream()
                .filter(entry -> entry.get("scheduledAt").toString().startsWith(day.toString())).toList();
    }

    private static List<Map<String, Object>> withPlates(List<Map<String, Object>> bookings, String plates) {
        return bookings.stream().filter(booking -> booking.get("plate").toString().startsWith(plates)).toList();
    }

    private static int inShop(ResultActions dashboard, String status) throws Exception {
        return read(dashboard, "$.inShop." + status);
    }

    private static int unassigned(ResultActions dashboard) throws Exception {
        return read(dashboard, "$.unassigned");
    }

    /** 23:59, this many days from today. */
    private LocalDateTime lastMinuteOf(int daysFromToday) {
        return inDays(daysFromToday + 1, 0).minusMinutes(1);
    }

    private Vehicle car(String plate) {
        return vehicle(plate, "Opel", "Astra", 2010, customer("Тања", "Таблова", "071 600 001"));
    }
}
