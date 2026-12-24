package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Make;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.Role;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_SHOP;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The demo work orders follow the app's own rules, on whatever day and at whatever hour the backend starts. They're
 * saved without the services, so nothing else would notice a demo record the app could never have made itself.
 */
class DemoWorkOrdersTest {

    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Skopje");

    /** Every move between two statuses there is; the first line of a log has no "from". */
    private static final Set<String> MOVES = Set.of("null-OPEN", "OPEN-IN_PROGRESS", "IN_PROGRESS-WAITING_FOR_PARTS",
            "WAITING_FOR_PARTS-IN_PROGRESS", "IN_PROGRESS-COMPLETED", "COMPLETED-IN_PROGRESS", "OPEN-CANCELLED",
            "IN_PROGRESS-CANCELLED", "WAITING_FOR_PARTS-CANCELLED", "null-BOOKED", "BOOKED-OPEN", "BOOKED-CANCELLED",
            "BOOKED-NO_SHOW");

    private record Demo(WorkOrder workOrder, List<PartLine> parts, List<WorkOrderStatusChange> log) {

        String plate() {
            return this.workOrder.getVehicle().getPlate();
        }

        WorkOrderStatus status() {
            return this.workOrder.getStatus();
        }

        /** When the car came in, or null for a booking whose car isn't here (yet). */
        Instant arrival() {
            return this.log.stream().filter(line -> line.getToStatus() == OPEN).findFirst()
                    .map(WorkOrderStatusChange::getChangedAt).orElse(null);
        }

        LocalDateTime scheduledAt() {
            return this.workOrder.getScheduledAt();
        }

        Instant lastChange() {
            return this.log.getLast().getChangedAt();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2026-12-21T10:30", // a Monday, so the day before is skipped
            "2026-12-20T12:00", // a Sunday
            "2026-12-22T07:15", // before the shop opens
            "2026-12-22T00:00", // midnight exactly
            "2026-12-22T00:05",
            "2026-12-22T23:59",
            "2026-03-30T08:00", // the day after the clocks go forward
            "2028-02-29T09:00"})
    void theStatusLogs_followTheRules_wheneverTheBackendStarts(String now) {
        Instant start = LocalDateTime.parse(now).atZone(SHOP_ZONE).toInstant();
        Instant startOfToday = LocalDate.parse(now.substring(0, 10)).atStartOfDay(SHOP_ZONE).toInstant();
        List<Demo> demos = demosAt(start);

        assertThat(demos).allSatisfy(demo -> {
            assertThat(demo.log()).extracting(line -> line.getFromStatus() + "-" + line.getToStatus())
                    .isSubsetOf(MOVES);
            assertThat(demo.log().getFirst().getFromStatus()).isNull();
            assertThat(demo.status()).isEqualTo(demo.log().getLast().getToStatus());
            assertThat(demo.log()).extracting(WorkOrderStatusChange::getChangedAt)
                    .isSortedAccordingTo(Comparator.naturalOrder())
                    .allMatch(moment -> !moment.isAfter(start));
            // Every line starts where the one before it ended.
            for (int i = 1; i < demo.log().size(); i++) {
                assertThat(demo.log().get(i).getFromStatus()).isEqualTo(demo.log().get(i - 1).getToStatus());
            }
        });
        assertThat(demos).filteredOn(demo -> demo.status() == COMPLETED && !demo.lastChange().isBefore(startOfToday))
                .as("completed today").hasSize(3);
        assertThat(demos).filteredOn(demo -> demo.arrival() != null && !demo.arrival().isBefore(startOfToday))
                .as("came in today").hasSize(4);
        assertThat(demos).allSatisfy(demo -> {
            boolean wasBooked = demo.log().getFirst().getToStatus() == BOOKED;
            assertThat(demo.scheduledAt() != null).isEqualTo(wasBooked);
            if (wasBooked) {
                // Booked before its time, for a whole minute, and marked as a no-show only once that time had come.
                Instant bookedFor = demo.scheduledAt().atZone(SHOP_ZONE).toInstant();
                assertThat(demo.log().getFirst().getChangedAt()).isBefore(bookedFor);
                assertThat(demo.scheduledAt()).isEqualTo(demo.scheduledAt().truncatedTo(ChronoUnit.MINUTES));
                assertThat(demo.status() != NO_SHOW || !demo.lastChange().isBefore(bookedFor)).isTrue();
            }
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "2026-12-21T10:30", // Monday
            "2026-12-22T10:30",
            "2026-12-23T07:15", // before the shop opens
            "2026-12-24T00:00", // midnight exactly
            "2026-12-25T23:59",
            "2026-12-26T10:30", // Saturday
            "2026-12-27T10:30"}) // Sunday
    void theCalendar_hasBookingsTodayThisWeekAndNext_wheneverTheBackendStarts(String now) {
        LocalDateTime start = LocalDateTime.parse(now);
        LocalDate today = start.toLocalDate();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Demo> booked = demosAt(start.atZone(SHOP_ZONE).toInstant()).stream()
                .filter(demo -> demo.scheduledAt() != null).toList();

        assertThat(booked).filteredOn(demo -> demo.scheduledAt().toLocalDate().equals(today)).as("today")
                .extracting(Demo::status).containsExactlyInAnyOrder(OPEN, OPEN, CANCELLED, NO_SHOW, BOOKED, BOOKED);
        assertThat(booked).filteredOn(demo -> !demo.scheduledAt().toLocalDate().isBefore(monday)
                && demo.scheduledAt().toLocalDate().isBefore(monday.plusWeeks(2))).as("this week and next")
                .hasSizeBetween(28, 38);
        assertThat(booked).filteredOn(demo -> !demo.scheduledAt().toLocalDate().equals(today)).allSatisfy(demo -> {
            assertThat(demo.scheduledAt().getDayOfWeek()).isNotEqualTo(DayOfWeek.SUNDAY);
            assertThat(demo.scheduledAt().toLocalTime()).isBetween(LocalTime.of(8, 0), LocalTime.of(15, 0));
        });
    }

    @Test
    void anOpenBooking_isForActiveRecords_andNeverTwiceForOneCarAtOneTime() {
        List<Demo> open = openBookings(demos());

        assertThat(open).allSatisfy(demo -> {
            assertThat(demo.workOrder().getVehicle().isActive()).isTrue();
            assertThat(demo.workOrder().getCustomer().isActive()).isTrue();
            assertThat(demo.workOrder().getMechanic() == null || demo.workOrder().getMechanic().isActive()).isTrue();
            assertThat(demo.workOrder().getCustomer()).isSameAs(demo.workOrder().getVehicle().getOwner());
        });
        assertThat(open).extracting(demo -> demo.plate() + demo.scheduledAt()).doesNotHaveDuplicates();
        // Other checks book, deactivate or move these, so nothing may stand in the way.
        assertThat(open).extracting(Demo::plate).doesNotContain("SK 1234 AB");
        assertThat(open).noneMatch(demo -> demo.workOrder().getCustomer().getLastName().equals("Димовски"));
    }

    @Test
    void theBookings_haveTheSpecialCasesTheReviewLooksFor() {
        List<Demo> demos = demos();
        List<Demo> open = openBookings(demos);
        LocalDateTime now = LocalDateTime.ofInstant(NOW, SHOP_ZONE);

        // Marko has several, one of them from yesterday and still not marked, and one far ahead.
        assertThat(open).filteredOn(demo -> isAssignedTo(demo, "marko")).hasSizeGreaterThanOrEqualTo(6)
                .anyMatch(demo -> demo.scheduledAt().isBefore(now.toLocalDate().atStartOfDay()))
                .anyMatch(demo -> demo.scheduledAt().isAfter(now.plusWeeks(2)));
        assertThat(open).anyMatch(demo -> demo.workOrder().getMechanic() == null);
        // Two different cars at the same time, and one car booked twice.
        assertThat(open.stream().map(Demo::scheduledAt).distinct().count()).isLessThan(open.size());
        assertThat(open.stream().map(Demo::plate).distinct().count()).isLessThan(open.size());
        // Арбен Шабани has one car in the shop and two bookings.
        assertThat(inShop(demos)).filteredOn(demo -> isFor(demo, "Шабани")).hasSize(1);
        assertThat(open).filteredOn(demo -> isFor(demo, "Шабани")).hasSize(2);
        // One car came a day before it was booked for.
        assertThat(demos).filteredOn(demo -> demo.scheduledAt() != null && demo.arrival() != null
                        && LocalDate.ofInstant(demo.arrival(), SHOP_ZONE).isBefore(demo.scheduledAt().toLocalDate()))
                .extracting(Demo::plate).containsExactly("TE 3380 AC");
        // Cancelled and no-show bookings from past weeks.
        LocalDate monday = now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        assertThat(demos).filteredOn(demo -> demo.arrival() == null && demo.scheduledAt().isBefore(monday.atStartOfDay()))
                .extracting(Demo::status).contains(CANCELLED, NO_SHOW).hasSizeGreaterThanOrEqualTo(5);
    }

    @Test
    void theBoard_hasWorkOrdersInEveryColumn_forEveryoneWhoCanBeAssigned() {
        List<Demo> demos = demos();

        assertThat(demos).filteredOn(demo -> demo.status() == OPEN).hasSize(7);
        assertThat(demos).filteredOn(demo -> demo.status() == OPEN && demo.workOrder().getMechanic() == null).hasSize(4);
        assertThat(demos).filteredOn(demo -> demo.status() == IN_PROGRESS).hasSize(6);
        assertThat(demos).filteredOn(demo -> demo.status() == WAITING_FOR_PARTS).hasSize(4);
        assertThat(demos).filteredOn(demo -> demo.status() == COMPLETED).hasSize(53);
        assertThat(demos).filteredOn(demo -> demo.status() == CANCELLED && demo.arrival() != null).hasSize(3);
        assertThat(inShop(demos)).filteredOn(demo -> demo.workOrder().getMechanic() != null)
                .extracting(demo -> demo.workOrder().getMechanic().getUsername())
                .containsOnly("marko", "stefan", "dejan", "admin")
                .contains("marko", "stefan", "dejan", "admin");
    }

    @Test
    void aCarInTheShop_isThereOnce_andIsActiveLikeItsOwnerAndMechanic() {
        List<Demo> inShop = inShop(demos());

        assertThat(inShop).extracting(Demo::plate).doesNotHaveDuplicates().doesNotContain("SK 1234 AB");
        assertThat(inShop).allSatisfy(demo -> {
            assertThat(demo.workOrder().getVehicle().isActive()).isTrue();
            assertThat(demo.workOrder().getCustomer().isActive()).isTrue();
            assertThat(demo.workOrder().getMechanic() == null || demo.workOrder().getMechanic().isActive()).isTrue();
        });
        // One customer has two cars in the shop, and Зоран Димовски, whom another check deactivates, has none.
        assertThat(inShop).filteredOn(demo -> demo.workOrder().getCustomer().getLastName().equals("Трајков")).hasSize(2);
        assertThat(inShop).noneMatch(demo -> demo.workOrder().getCustomer().getLastName().equals("Димовски"));
    }

    @Test
    void aStartedOrCompletedWorkOrder_hasWhatThatNeeds() {
        assertThat(demos()).allSatisfy(demo -> {
            boolean completed = demo.log().stream().anyMatch(line -> line.getToStatus() == COMPLETED);
            WorkOrder workOrder = demo.workOrder();
            if (completed) {
                assertThat(workOrder.getWorkDone()).isNotBlank();
                assertThat(workOrder.getMechanic()).isNotNull();
                assertThat(workOrder.getCompletedAt()).isEqualTo(demo.log().stream()
                        .filter(line -> line.getToStatus() == COMPLETED).findFirst().orElseThrow().getChangedAt());
            } else {
                assertThat(workOrder.getCompletedAt()).isNull();
            }
            assertThat(workOrder.getReason()).isNotBlank().hasSizeLessThanOrEqualTo(500);
            assertThat(demo.parts()).allSatisfy(part -> {
                assertThat(part.getName()).isNotBlank().hasSizeLessThanOrEqualTo(100);
                assertThat(part.getQuantity()).isPositive().isLessThan(new BigDecimal("10000"));
                assertThat(part.getQuantity().scale()).isLessThanOrEqualTo(2);
            });
        });
    }

    @Test
    void theMileage_risesFromVisitToVisit_apartFromCancelledOnes() {
        Map<String, List<Demo>> byPlate = demos().stream()
                .filter(demo -> demo.status() != CANCELLED && demo.workOrder().getMileageAtIntake() != null)
                .sorted(Comparator.comparing(Demo::arrival))
                .collect(Collectors.groupingBy(Demo::plate));

        assertThat(byPlate).allSatisfy((plate, visits) -> assertThat(visits)
                .extracting(demo -> demo.workOrder().getMileageAtIntake())
                .doesNotHaveDuplicates()
                .isSortedAccordingTo(Comparator.naturalOrder()));
        assertThat(byPlate.get("SK 1234 AB").getLast().workOrder().getMileageAtIntake()).isEqualTo(152_300);
    }

    @Test
    void theHistory_goesBackAYear_andHasTheSpecialCases() {
        List<Demo> demos = demos();
        Instant yearAgo = NOW.atZone(SHOP_ZONE).minusYears(1).toInstant();

        assertThat(demos).allMatch(demo -> demo.log().getFirst().getChangedAt().isAfter(yearAgo));
        assertThat(demos).filteredOn(demo -> demo.status() == COMPLETED)
                .extracting(demo -> demo.workOrder().getMechanic().getUsername())
                .contains("marko", "stefan", "dejan", "goran", "admin");
        assertThat(demos).filteredOn(demo -> demo.log().stream().anyMatch(line -> line.getFromStatus() == COMPLETED))
                .as("reopened").extracting(Demo::plate).containsExactly("SK 6642 BD");
        assertThat(demos).filteredOn(demo -> demo.workOrder().getCustomer() != demo.workOrder().getVehicle().getOwner())
                .as("done for an earlier owner").extracting(Demo::plate).containsExactly("SK 2754 AR");
        assertThat(DemoVehicles.ALL).filteredOn(vehicle -> demos.stream()
                .noneMatch(demo -> demo.plate().equals(vehicle.plate()))).as("can be deleted").hasSize(12);
    }

    private static final Instant NOW = Instant.parse("2026-12-21T10:00:00Z");

    private static List<Demo> demos() {
        return demosAt(NOW);
    }

    private static List<Demo> inShop(List<Demo> demos) {
        return demos.stream().filter(demo -> IN_SHOP.contains(demo.status())).toList();
    }

    private static List<Demo> openBookings(List<Demo> demos) {
        return demos.stream().filter(demo -> demo.status() == BOOKED).toList();
    }

    private static boolean isAssignedTo(Demo demo, String username) {
        User mechanic = demo.workOrder().getMechanic();
        return mechanic != null && mechanic.getUsername().equals(username);
    }

    private static boolean isFor(Demo demo, String lastName) {
        return demo.workOrder().getCustomer().getLastName().equals(lastName);
    }

    /** The demo work orders as they would be saved if the backend started at this moment. */
    private static List<Demo> demosAt(Instant now) {
        Map<String, Customer> customers = byKey(
                DemoCustomers.ALL.stream().map(DemoCustomers.DemoCustomer::toCustomer), Customer::getPhone);
        Map<String, Make> makes = byKey(DataInitializer.MAKES.stream().map(Make::new), Make::getName);
        Map<String, Vehicle> vehicles = byKey(
                DemoVehicles.ALL.stream().map(demo -> demo.toVehicle(makes, customers)), Vehicle::getPlate);
        User goran = new User("goran", "hash", "Горан", Role.ROLE_MECHANIC);
        goran.setActive(false);
        Map<String, User> users = byKey(Stream.of(new User("admin", "hash", "Никола", Role.ROLE_ADMIN),
                new User("marko", "hash", "Марко", Role.ROLE_MECHANIC),
                new User("stefan", "hash", "Стефан", Role.ROLE_MECHANIC),
                new User("dejan", "hash", "Дејан", Role.ROLE_MECHANIC), goran), User::getUsername);
        DemoTimeline timeline = new DemoTimeline(Clock.fixed(now, SHOP_ZONE));

        return DemoWorkOrders.ALL.stream().map(demo -> {
            WorkOrder workOrder = demo.toWorkOrder(vehicles, customers, users, timeline);
            return new Demo(workOrder, demo.toParts(workOrder), demo.toStatusLog(workOrder, users, timeline));
        }).toList();
    }

    private static <T> Map<String, T> byKey(Stream<T> records, Function<T, String> key) {
        return records.collect(Collectors.toMap(key, Function.identity()));
    }
}
