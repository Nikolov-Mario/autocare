package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The week calendar's data: which bookings a week has, in what order, and what an entry shows.
 * <p>
 * The calendar shows everything that is booked for a week, and all tests share one database. So each test here has a
 * week of its own, years ago, for which no other test books anything. Phones in this class start with 0713; plates
 * with WE.
 */
class BookingCalendarApiTest extends WorkOrderApiTestSupport {

    /** Monday 31.12.2018 to Sunday 06.01.2019. */
    @Test
    void theWeek_isFromMondayMidnightToSunday2359_whicheverOfItsDaysIsAskedFor_overNewYearToo() throws Exception {
        booking(car("WE 100"), LocalDateTime.parse("2018-12-30T23:59"));
        WorkOrder first = booking(car("WE 101"), LocalDateTime.parse("2018-12-31T00:00"));
        WorkOrder middle = booking(car("WE 102"), LocalDateTime.parse("2019-01-02T09:00"));
        WorkOrder last = booking(car("WE 103"), LocalDateTime.parse("2019-01-06T23:59"));
        booking(car("WE 104"), LocalDateTime.parse("2019-01-07T00:00"));

        for (LocalDate day = LocalDate.parse("2018-12-31"); day.isBefore(LocalDate.parse("2019-01-07"));
                day = day.plusDays(1)) {
            week(day).andExpect(status().isOk())
                    .andExpect(jsonPath("$[*].id", contains(ids(first, middle, last))));
        }
        week("2018-12-30").andExpect(jsonPath("$[*].plate", contains("WE 100")));
        week("2019-01-07").andExpect(jsonPath("$[*].plate", contains("WE 104")));
    }

    /** Each is at its booked time with its status now, also when the car came in the week before or after. */
    @Test
    void everyBookingOfTheWeek_isThere_whateverBecameOfIt_butNoWalkIn() throws Exception {
        LocalDateTime monday = LocalDateTime.parse("2017-03-06T09:00");
        Instant weekBefore = Instant.parse("2017-03-01T10:00:00Z");
        Instant sameWeek = Instant.parse("2017-03-08T10:00:00Z");
        Instant weekAfter = Instant.parse("2017-03-15T10:00:00Z");
        booking(car("WE 110"), monday);
        moved(booking(car("WE 111"), monday.plusDays(1)), OPEN, weekBefore);
        arrivedAndThen(booking(car("WE 112"), monday.plusDays(2)), weekAfter, IN_PROGRESS);
        arrivedAndThen(booking(car("WE 113"), monday.plusDays(3)), sameWeek, IN_PROGRESS, WAITING_FOR_PARTS);
        arrivedAndThen(booking(car("WE 114"), monday.plusDays(4)), sameWeek, IN_PROGRESS, COMPLETED);
        moved(booking(car("WE 115"), monday.plusDays(5)), CANCELLED, weekBefore);
        arrivedAndThen(booking(car("WE 116"), monday.plusDays(5).plusHours(1)), sameWeek, CANCELLED);
        moved(booking(car("WE 117"), monday.plusDays(6)), NO_SHOW, weekAfter);
        workOrder(car("WE 118"), COMPLETED, null, sameWeek);

        week("2017-03-08")
                .andExpect(jsonPath("$[*].plate", contains("WE 110", "WE 111", "WE 112", "WE 113", "WE 114",
                        "WE 115", "WE 116", "WE 117")))
                .andExpect(jsonPath("$[*].status", contains("BOOKED", "OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS",
                        "COMPLETED", "CANCELLED", "CANCELLED", "NO_SHOW")))
                .andExpect(jsonPath("$[*].scheduledAt", contains("2017-03-06T09:00:00", "2017-03-07T09:00:00",
                        "2017-03-08T09:00:00", "2017-03-09T09:00:00", "2017-03-10T09:00:00", "2017-03-11T09:00:00",
                        "2017-03-11T10:00:00", "2017-03-12T09:00:00")));
        week("2017-03-01").andExpect(jsonPath("$", empty()));
        week("2017-03-15").andExpect(jsonPath("$", empty()));
    }

    @Test
    void theOrder_isByTime_andForTheSameTimeByWhichWasBookedFirst() throws Exception {
        LocalDateTime nine = LocalDateTime.parse("2016-05-10T09:00");
        WorkOrder last = booking(car("WE 120"), nine.plusDays(1));
        WorkOrder second = booking(car("WE 121"), nine);
        WorkOrder third = booking(car("WE 122"), nine);
        WorkOrder first = booking(car("WE 123"), nine.minusMinutes(1));

        week("2016-05-10").andExpect(jsonPath("$[*].id", contains(ids(first, second, third, last))));
    }

    @Test
    void anEntry_showsTheTimeTheCarTheReasonTheMechanicAndTheCustomersName_andNothingElse() throws Exception {
        User mechanic = createMechanic("we.mechanic", "Механичар Календарски", PASSWORD);
        String longReason = "Чука напред лево. ".repeat(27).strip();
        WorkOrder given = booking(car("WE 130"), LocalDateTime.parse("2015-06-02T09:30"), mechanic, longReason);
        booking(car("WE 131"), LocalDateTime.parse("2015-06-03T09:00"));

        ResultActions calendar = week("2015-06-02")
                .andExpect(jsonPath("$[0].id").value(given.getId()))
                .andExpect(jsonPath("$[0].status").value("BOOKED"))
                .andExpect(jsonPath("$[0].scheduledAt").value("2015-06-02T09:30:00"))
                .andExpect(jsonPath("$[0].plate").value("WE 130"))
                .andExpect(jsonPath("$[0].make").value("Opel"))
                .andExpect(jsonPath("$[0].model").value("Astra"))
                .andExpect(jsonPath("$[0].reason").value(longReason))
                .andExpect(jsonPath("$[0].customer.firstName").value("Калина"))
                .andExpect(jsonPath("$[0].customer.lastName").value("Календарска"))
                .andExpect(jsonPath("$[0].mechanic.id").value(mechanic.getId()))
                .andExpect(jsonPath("$[0].mechanic.name").value("Механичар Календарски"))
                .andExpect(jsonPath("$[1].mechanic").isEmpty());

        for (String entry : new String[]{"$[0]", "$[1]"}) {
            assertThat(fields(calendar, entry)).containsExactlyInAnyOrder("id", "status", "scheduledAt", "plate",
                    "make", "model", "reason", "customer", "mechanic");
            assertThat(fields(calendar, entry + ".customer")).as("without the phone")
                    .containsExactlyInAnyOrder("firstName", "lastName");
        }
        assertThat(fields(calendar, "$[0].mechanic")).containsExactlyInAnyOrder("id", "name");
    }

    /** The car was finished and then sold: the calendar still has the customer who came with it. */
    @Test
    void theCustomer_isTheOneTheBookingWasMadeFor_notTheCarsNewOwner() throws Exception {
        Vehicle car = car("WE 140");
        arrivedAndThen(booking(car, LocalDateTime.parse("2014-04-08T09:00")), Instant.parse("2014-04-08T07:00:00Z"),
                IN_PROGRESS, COMPLETED);
        changeOwner(car, customer("Купувач", "Календарски", "071 300 002")).andExpect(status().isOk());

        week("2014-04-08").andExpect(jsonPath("$[*].customer.firstName", contains("Калина")));
    }

    /** Through the API, so this one has to be in the future. Another test could book something for the same week. */
    @Test
    void aBookingThatIsMovedToAnotherWeek_movesInTheCalendar() throws Exception {
        LocalDateTime monday = inDays(1100, 9).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        WorkOrder booking = saved(book(this.admin, car("WE 150"), monday, REASON, null).andExpect(status().isOk()));
        week(monday.toLocalDate()).andExpect(jsonPath(withId("$[%s].plate", booking), contains("WE 150")));

        editBooking(this.admin, booking, monday.plusWeeks(1), REASON).andExpect(status().isOk());

        week(monday.toLocalDate()).andExpect(jsonPath(withId("$[%s]", booking), empty()));
        week(monday.toLocalDate().plusWeeks(1))
                .andExpect(jsonPath(withId("$[%s].plate", booking), contains("WE 150")));
    }

    @Test
    void aWeekWithoutBookings_isAnEmptyList() throws Exception {
        week("2001-05-10").andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void aWeekThatIsMissing_orIsNotADate_isAnInvalidRequest() throws Exception {
        this.mockMvc.perform(get("/api/work-orders/bookings").session(this.admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        for (String wrong : new String[]{"", "24.12.2026", "2026-12", "2026-W52", "2026-02-30", "2026-12-24T09:00",
                "утре"}) {
            week(wrong).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    private ResultActions week(Object day) throws Exception {
        return this.mockMvc.perform(get("/api/work-orders/bookings").param("week", day.toString()).session(this.admin));
    }

    /** The car comes at this moment, and each later step is a minute after the one before. */
    private void arrivedAndThen(WorkOrder booking, Instant arrivedAt, WorkOrderStatus... steps) {
        WorkOrder job = moved(booking, OPEN, arrivedAt);
        for (int step = 0; step < steps.length; step++) {
            job = moved(job, steps[step], arrivedAt.plusSeconds(60L * (step + 1)));
        }
    }

    private Vehicle car(String plate) {
        Customer owner = customer("Калина", "Календарска", "071 300 001");
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }
}
