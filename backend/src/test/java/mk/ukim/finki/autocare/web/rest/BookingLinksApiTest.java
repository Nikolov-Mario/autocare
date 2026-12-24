package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * What open bookings change for mechanics, customers and vehicles: deactivating a mechanic unassigns their bookings;
 * while a car has an open booking, it and its customer can't be deactivated and its owner can't be changed; and the
 * refusal lists every booking, after the jobs in the shop.
 * <p>
 * What work orders in the shop change is in {@code WorkOrderLinksApiTest}, together with deleting. Phones in this class
 * start with 0715; plates with WV.
 */
class BookingLinksApiTest extends WorkOrderApiTestSupport {

    private static final String ONE_IN_THE_WAY =
            "Прво откажете го терминот или, ако поминал, означете „Не се појави“.";

    private static final String SEVERAL_IN_THE_WAY =
            "Прво откажете ги термините или, ако поминале, означете „Не се појави“.";

    @Test
    void deactivatingAMechanic_unassignsTheirOpenBookings_andNothingElse() throws Exception {
        Customer owner = customer("Горица", "Врска", "071 500 001");
        User leaving = createMechanic("wv.leaving", "Заминува Закажан", PASSWORD);
        User colleague = createMechanic("wv.colleague", "Останува Закажан", PASSWORD);
        List<WorkOrder> open = List.of(
                booking(car("WV 100", owner), inDays(2, 9), leaving),
                booking(car("WV 101", owner), inDays(700, 9), leaving),
                booking(car("WV 102", owner), inDays(-9, 9), leaving));
        WorkOrder cancelled = moved(booking(car("WV 103", owner), inDays(2, 9), leaving), CANCELLED, now());
        WorkOrder noShow = moved(booking(car("WV 104", owner), inDays(-9, 9), leaving), NO_SHOW, now());
        WorkOrder colleagues = booking(car("WV 105", owner), inDays(2, 9), colleague);

        act("users", leaving, "deactivate").andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));

        for (WorkOrder booking : open) {
            WorkOrder now = reload(booking);
            assertThat(now.getMechanic()).as(booking.getScheduledAt().toString()).isNull();
            assertThat(now.getStatus()).isEqualTo(BOOKED);
            assertThat(now.getScheduledAt()).isEqualTo(booking.getScheduledAt());
            assertThat(statusLog(booking)).as("no log line for it").containsExactly("— → BOOKED");
        }
        assertThat(reload(cancelled).getMechanic().getId()).isEqualTo(leaving.getId());
        assertThat(reload(noShow).getMechanic().getId()).isEqualTo(leaving.getId());
        assertThat(reload(colleagues).getMechanic().getId()).isEqualTo(colleague.getId());

        act("users", leaving, "reactivate").andExpect(status().isOk());

        assertThat(reload(open.getFirst()).getMechanic()).as("reactivating doesn't give it back").isNull();
    }

    /** One whose time has passed is open too, until it's marked as arrived, cancelled or a no-show. */
    @ParameterizedTest
    @ValueSource(ints = {2, 700, -9})
    void deactivatingABookedVehicle_isRefused_namingTheBooking_alsoWhenItsTimeHasPassed(int days) throws Exception {
        Vehicle car = car("WV 200 " + Math.abs(days), customer("Горица", "Врска", "071 500 001"));
        WorkOrder booking = booking(car, inDays(days, 9));

        act("vehicles", car, "deactivate")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_BOOKED"))
                .andExpect(jsonPath("$.message").value("Возилото %s не може да се деактивира додека има закажан "
                        .formatted(car.getPlate()) + "термин: " + written(inDays(days, 9)) + " (" + REASON + "). "
                        + ONE_IN_THE_WAY))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.details.vehicleId").value(car.getId()))
                .andExpect(jsonPath("$.details.plate").value(car.getPlate()))
                .andExpect(jsonPath("$.details.workOrderId").value(booking.getId()))
                .andExpect(jsonPath("$.details.status").value("BOOKED"))
                .andExpect(jsonPath("$.details.inShopCount").value(0))
                .andExpect(jsonPath("$.details.bookingCount").value(1));

        assertThat(this.vehicleRepository.findById(car.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void severalBookings_areAllListed_theEarliestFirst_afterTheJobInTheShop() throws Exception {
        Customer owner = customer("Горица", "Повеќе", "071 500 002");
        Vehicle car = car("WV 210", owner);
        booking(car, inDays(30, 10), null, "Зимски гуми");
        WorkOrder earliest = booking(car, inDays(-1, 9), null, "Не пали");
        booking(car, inDays(2, 9), null, "Редовен сервис");
        moved(booking(car, inDays(3, 9), null, "Откажано"), CANCELLED, now());
        String bookings = "%s (Не пали); %s (Редовен сервис); %s (Зимски гуми). ".formatted(written(inDays(-1, 9)),
                written(inDays(2, 9)), written(inDays(30, 10))) + SEVERAL_IN_THE_WAY;

        act("vehicles", car, "deactivate")
                .andExpect(jsonPath("$.message").value("Возилото WV 210 не може да се деактивира додека има закажани "
                        + "термини: " + bookings))
                .andExpect(jsonPath("$.details.workOrderId").value(earliest.getId()))
                .andExpect(jsonPath("$.details.bookingCount").value(3));

        WorkOrder job = workOrder(car, IN_PROGRESS, null, daysAgo(1));
        act("vehicles", car, "deactivate")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"))
                .andExpect(jsonPath("$.message").value("Возилото WV 210 не може да се деактивира додека е во сервисот: "
                        + "налог од " + day(daysAgo(1)) + ", „Во тек“ (" + REASON + "). "
                        + "Прво завршете го или откажете го налогот. Има и закажани термини: " + bookings))
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()))
                .andExpect(jsonPath("$.details.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.details.inShopCount").value(1))
                .andExpect(jsonPath("$.details.bookingCount").value(3));
    }

    @Test
    void deactivatingACustomer_withOpenBookings_isRefused_namingEachWithItsPlate() throws Exception {
        Customer customer = customer("Горица", "Закажана", "071 500 003");
        Vehicle first = car("WV 220", customer);
        WorkOrder booking = booking(first, inDays(2, 9), null, "Зимски гуми");

        act("customers", customer, "deactivate")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_VEHICLE_BOOKED"))
                .andExpect(jsonPath("$.message").value("Клиентот Горица Закажана не може да се деактивира додека има "
                        + "закажан термин: WV 220, " + written(inDays(2, 9)) + " (Зимски гуми). " + ONE_IN_THE_WAY))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.details.customerId").value(customer.getId()))
                .andExpect(jsonPath("$.details.name").value("Горица Закажана"))
                .andExpect(jsonPath("$.details.vehicleId").value(first.getId()))
                .andExpect(jsonPath("$.details.plate").value("WV 220"))
                .andExpect(jsonPath("$.details.workOrderId").value(booking.getId()))
                .andExpect(jsonPath("$.details.status").value("BOOKED"))
                .andExpect(jsonPath("$.details.inShopCount").value(0))
                .andExpect(jsonPath("$.details.bookingCount").value(1));

        Vehicle second = car("WV 221", customer);
        booking(second, inDays(1, 9), null, "Не пали");
        WorkOrder job = workOrder(car("WV 222", customer), OPEN, null, daysAgo(1));
        act("customers", customer, "deactivate")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_VEHICLE_IN_SHOP"))
                .andExpect(jsonPath("$.message").value(("Клиентот Горица Закажана не може да се деактивира додека има "
                        + "возило во сервисот: WV 222, налог од %s, „Отворен“ (%s). Прво завршете го или откажете го "
                        + "налогот. Има и закажани термини: WV 221, %s (Не пали); WV 220, %s (Зимски гуми). ")
                        .formatted(day(daysAgo(1)), REASON, written(inDays(1, 9)), written(inDays(2, 9)))
                        + SEVERAL_IN_THE_WAY))
                .andExpect(jsonPath("$.details.plate").value("WV 222"))
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()))
                .andExpect(jsonPath("$.details.inShopCount").value(1))
                .andExpect(jsonPath("$.details.bookingCount").value(2));

        assertThat(this.customerRepository.findById(customer.getId()).orElseThrow().isActive()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"CANCELLED", "NO_SHOW"})
    void onceTheBookingIsCancelledOrANoShow_theVehicleAndTheCustomer_canBeDeactivated(WorkOrderStatus end)
            throws Exception {
        Customer customer = customer("Горица", "Слободна", "071 501 00" + end.ordinal());
        Vehicle car = car("WV 23" + end.ordinal(), customer);
        WorkOrder booking = booking(car, inDays(-1, 9));
        act("vehicles", car, "deactivate").andExpect(status().isConflict());
        act("customers", customer, "deactivate").andExpect(status().isConflict());

        move(this.admin, booking, BOOKED, end).andExpect(status().isOk());

        act("vehicles", car, "deactivate").andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        act("customers", customer, "deactivate").andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.workOrderCount").value(1));
    }

    /** From then on it's the car in the shop that stands in the way. */
    @Test
    void onceTheCarArrives_theRefusalIsForTheJobInTheShop() throws Exception {
        Customer customer = customer("Горица", "Пристигната", "071 500 004");
        Vehicle car = car("WV 240", customer);
        move(this.admin, booking(car, inDays(2, 9)), BOOKED, OPEN).andExpect(status().isOk());

        assertThat(message(act("vehicles", car, "deactivate").andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"))))
                .contains("налог од " + day(now()) + ", „Отворен“").doesNotContain("термин");
        act("customers", customer, "deactivate").andExpect(jsonPath("$.code").value("CUSTOMER_VEHICLE_IN_SHOP"));
    }

    @Test
    void changingTheOwner_ofABookedCar_isRefused_untilTheBookingIsCancelled() throws Exception {
        Customer seller = customer("Горица", "Продава", "071 500 005");
        Customer buyer = customer("Горица", "Купува", "071 500 006");
        Vehicle car = car("WV 300", seller);
        WorkOrder booking = booking(car, inDays(2, 9));

        changeOwner(car, buyer)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_BOOKED"))
                .andExpect(jsonPath("$.message").value("Сопственикот на WV 300 не може да се смени додека возилото има "
                        + "закажан термин: " + written(inDays(2, 9)) + " (" + REASON + "). " + ONE_IN_THE_WAY))
                .andExpect(jsonPath("$.details.workOrderId").value(booking.getId()));
        assertThat(ownerId(car)).isEqualTo(seller.getId());

        move(this.admin, booking, BOOKED, CANCELLED).andExpect(status().isOk());
        changeOwner(car, buyer).andExpect(status().isOk()).andExpect(jsonPath("$.owner.id").value(buyer.getId()));
        open(this.admin, booking).andExpect(jsonPath("$.customer.lastName").value("Продава"));
    }

    @Test
    void choosingTheCurrentOwnerAgain_isFineWhileTheCarIsBooked() throws Exception {
        Customer owner = customer("Горица", "Врска", "071 500 001");
        Vehicle car = car("WV 310", owner);
        booking(car, inDays(2, 9));

        changeOwner(car, owner).andExpect(status().isOk()).andExpect(jsonPath("$.owner.id").value(owner.getId()));
    }

    /** Whatever is wrong with the new owner, the booking is said first. */
    @Test
    void changingTheOwner_ofABookedCar_isRefusedForThat_beforeAnythingAboutTheNewOwner() throws Exception {
        Vehicle car = car("WV 320", customer("Горица", "Врска", "071 500 001"));
        booking(car, inDays(-1, 9));

        changeOwner(car, inactiveCustomer("Горица", "Неактивна", "071 500 007"))
                .andExpect(jsonPath("$.code").value("VEHICLE_BOOKED"));
        send(this.admin, post("/api/vehicles/" + car.getId() + "/change-owner"), json("ownerId", 999999))
                .andExpect(jsonPath("$.code").value("VEHICLE_BOOKED"));
    }

    /** A refused walk-in or arrival names only the job in the shop, never a booking. */
    @Test
    void aRefusedWalkIn_ofABookedCarInTheShop_namesOnlyTheJob() throws Exception {
        Vehicle car = car("WV 330", customer("Горица", "Врска", "071 500 001"));
        booking(car, inDays(2, 9));
        workOrder(car, OPEN, null, daysAgo(1));

        ResultActions refusal = send(this.admin, post("/api/work-orders/add"),
                json("vehicleId", car.getId(), "reason", "Не работи климата")).andExpect(status().isConflict());

        assertThat(message(refusal)).contains("налог од " + day(daysAgo(1)))
                .doesNotContain(written(inDays(2, 9)));
    }

    private Long ownerId(Vehicle car) {
        return this.vehicleRepository.findById(car.getId()).orElseThrow().getOwner().getId();
    }

    private Vehicle car(String plate, Customer owner) {
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }
}
