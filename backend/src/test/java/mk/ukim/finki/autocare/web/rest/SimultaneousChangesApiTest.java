package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.dto.BookingDto;
import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
import mk.ukim.finki.autocare.model.dto.NewBookingDto;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.OwnerChangeDto;
import mk.ukim.finki.autocare.model.dto.PartLineDto;
import mk.ukim.finki.autocare.model.dto.StatusChangeDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderDto;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.service.CustomerService;
import mk.ukim.finki.autocare.service.UserService;
import mk.ukim.finki.autocare.service.VehicleService;
import mk.ukim.finki.autocare.service.WorkOrderService;
import mk.ukim.finki.autocare.service.WorkOrderStatusService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Two people acting at the same moment: the first change counts, and the second waits for it and then goes by what it
 * left behind.
 * <p>
 * Nothing here depends on luck. The first change is made in a transaction that the test keeps open, the second is
 * sent as a request meanwhile, and the test checks that it waits (see {@link #sentDuring}). Phones in this class start
 * with 0746; plates with WZ.
 */
class SimultaneousChangesApiTest extends WorkOrderApiTestSupport {

    /** How long the second request gets to show that it doesn't wait. It normally answers in a few milliseconds. */
    private static final long WAIT_MILLIS = 300;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private WorkOrderStatusService workOrderStatusService;

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private CustomerService customerService;

    @Autowired
    private UserService userService;

    private final ExecutorService otherPerson = Executors.newSingleThreadExecutor();

    private User mechanic;
    private MockHttpSession mechanicSession;
    private Long adminId;

    @BeforeEach
    void givenAMechanic() throws Exception {
        this.mechanicSession = logInAsMechanic("wz.mechanic", "Механичар Истовремен");
        this.mechanic = this.userRepository.findByUsername("wz.mechanic").orElseThrow();
        this.adminId = adminUser().getId();
    }

    @AfterEach
    void stopTheOtherPerson() {
        this.otherPerson.shutdownNow();
    }

    @Test
    void ofTwoStatusMoves_theFirstCounts_andTheSecondIsToldTheStatusNow() throws Exception {
        WorkOrder job = readyToComplete("WZ 100");

        sentDuring(() -> moveTo(job, IN_PROGRESS, CANCELLED),
                () -> move(this.mechanicSession, job, IN_PROGRESS, COMPLETED))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_STATUS_CHANGED"))
                .andExpect(jsonPath("$.details.status").value("CANCELLED"));

        assertThat(reload(job).getStatus()).isEqualTo(CANCELLED);
        assertThat(reload(job).getCompletedAt()).isNull();
        assertThat(statusLog(job)).containsExactly("— → OPEN", "OPEN → IN_PROGRESS", "IN_PROGRESS → CANCELLED");
    }

    @Test
    void aWalkInSavedTwice_isSavedOnce() throws Exception {
        Vehicle car = car("WZ 110", owner());

        sentDuring(() -> this.workOrderService.addWalkIn(this.adminId, new NewWalkInDto(car.getId(), REASON, null)),
                () -> walkIn(car))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_IN_SHOP"));

        assertThat(this.workOrderRepository.countByVehicle(car)).isEqualTo(1);
    }

    @Test
    void ofTwoEditsOfTheSamePage_theFirstIsSaved_andNothingOfTheSecond() throws Exception {
        WorkOrder job = workOrder(car("WZ 120", owner()), IN_PROGRESS, this.mechanic);

        sentDuring(() -> this.workOrderService.edit(job.getId(), this.adminId, new WorkOrderDto(0, null, null, null,
                        List.of(new PartLineDto(null, "Плочки", BigDecimal.ONE)))),
                () -> edit(this.mechanicSession, job, form(0, 152300, "Сменето масло", null, part(null, "Масло", 4))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_EDITED"));

        assertThat(reload(job).getEditVersion()).isEqualTo(1);
        assertThat(reload(job).getWorkDone()).isNull();
        assertThat(this.partLineRepository.findByWorkOrderOrderById(job)).extracting(PartLine::getName)
                .containsExactly("Плочки");
    }

    @Test
    void anEdit_whileTheJobIsBeingCompleted_findsItReadOnly() throws Exception {
        WorkOrder job = readyToComplete("WZ 130");

        sentDuring(() -> moveTo(job, IN_PROGRESS, COMPLETED),
                () -> edit(this.mechanicSession, job, form(0, null, "", null)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_READ_ONLY"));

        assertThat(reload(job).getWorkDone()).isNotBlank();
    }

    @Test
    void completing_whileTheWorkDoneIsBeingEmptied_isRefused() throws Exception {
        WorkOrder job = readyToComplete("WZ 131");

        sentDuring(() -> this.workOrderService.edit(job.getId(), this.adminId,
                        new WorkOrderDto(0, null, "", null, List.of())),
                () -> move(this.mechanicSession, job, IN_PROGRESS, COMPLETED))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_DONE_REQUIRED"));

        assertThat(reload(job).getStatus()).isEqualTo(IN_PROGRESS);
    }

    @Test
    void completing_whileTheMechanicIsBeingTakenOff_isRefused() throws Exception {
        WorkOrder job = readyToComplete("WZ 140");

        sentDuring(() -> this.workOrderService.assign(job.getId(), new MechanicChangeDto(null)),
                () -> move(this.admin, job, IN_PROGRESS, COMPLETED))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_REQUIRED"));

        assertThat(reload(job).getStatus()).isEqualTo(IN_PROGRESS);
    }

    @Test
    void deactivatingAVehicle_whileItComesIn_isRefused() throws Exception {
        Vehicle car = car("WZ 150", owner());

        sentDuring(() -> this.workOrderService.addWalkIn(this.adminId, new NewWalkInDto(car.getId(), REASON, null)),
                () -> act("vehicles", car, "deactivate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"));

        assertThat(this.vehicleRepository.findById(car.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void aWalkIn_whileTheVehicleIsBeingDeactivated_isRefused() throws Exception {
        Vehicle car = car("WZ 151", owner());

        sentDuring(() -> this.vehicleService.deactivate(car.getId()), () -> walkIn(car))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_INACTIVE"));

        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();
    }

    /** The work order belongs to whoever owns the car once the change of owner is saved. */
    @Test
    void aWalkIn_whileTheOwnerIsBeingChanged_isForTheNewOwner() throws Exception {
        Vehicle car = car("WZ 152", owner());
        Customer buyer = customer("Купувач", "Истовремен", "074 600 002");

        sentDuring(() -> this.vehicleService.changeOwner(car.getId(), new OwnerChangeDto(buyer.getId())),
                () -> walkIn(car)).andExpect(status().isOk());

        assertThat(this.workOrderRepository.countByCustomer(buyer)).isEqualTo(1);
    }

    @Test
    void deactivatingACustomer_whileTheirJobIsBeingReopened_isRefused() throws Exception {
        Customer customer = customer("Клиент", "Повторен", "074 600 003");
        WorkOrder job = workOrder(car("WZ 160", customer), COMPLETED, this.mechanic);

        sentDuring(() -> moveTo(job, COMPLETED, IN_PROGRESS), () -> act("customers", customer, "deactivate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_VEHICLE_IN_SHOP"));

        assertThat(this.customerRepository.findById(customer.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void reopeningAJob_whileItsCustomerIsBeingDeactivated_isRefused() throws Exception {
        Customer customer = customer("Клиент", "Деактивиран", "074 600 004");
        WorkOrder job = workOrder(car("WZ 161", customer), COMPLETED, this.mechanic);

        sentDuring(() -> this.customerService.deactivate(customer.getId()),
                () -> move(this.admin, job, COMPLETED, IN_PROGRESS))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"));

        assertThat(reload(job).getStatus()).isEqualTo(COMPLETED);
    }

    @Test
    void deactivatingAMechanic_whileTheyAreGivenAJob_takesThatJobFromThemToo() throws Exception {
        User leaving = createMechanic("wz.leaving", "Заминува Истовремен", PASSWORD);
        WorkOrder job = workOrder(car("WZ 170", owner()), OPEN);

        sentDuring(() -> this.workOrderService.assign(job.getId(), new MechanicChangeDto(leaving.getId())),
                () -> act("users", leaving, "deactivate")).andExpect(status().isOk());

        assertThat(reload(job).getMechanic()).isNull();
    }

    @Test
    void givingAJobToAMechanic_whileTheyAreBeingDeactivated_isRefused() throws Exception {
        User leaving = createMechanic("wz.left", "Замина Истовремен", PASSWORD);
        WorkOrder job = workOrder(car("WZ 171", owner()), OPEN);

        sentDuring(() -> this.userService.deactivate(leaving.getId()), () -> assign(this.admin, job, leaving))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_INACTIVE"));

        assertThat(reload(job).getMechanic()).isNull();
    }

    @Test
    void aBookingSavedTwice_isSavedOnce() throws Exception {
        Vehicle car = car("WZ 200", owner());

        sentDuring(() -> bookFirst(car, inDays(4, 9), null), () -> book(this.admin, car, inDays(4, 9), REASON, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_BOOKED"));

        assertThat(this.workOrderRepository.countByVehicle(car)).isEqualTo(1);
    }

    @Test
    void twoBookingsOfTheSameCar_movedToOneTime_doNotBothGetIt() throws Exception {
        Vehicle car = car("WZ 201", owner());
        WorkOrder first = booking(car, inDays(4, 9));
        WorkOrder second = booking(car, inDays(5, 9));

        sentDuring(() -> this.workOrderService.editBooking(first.getId(), new BookingDto(inDays(6, 9), REASON)),
                () -> editBooking(this.admin, second, inDays(6, 9), REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_BOOKED"))
                .andExpect(jsonPath("$.details.workOrderId").value(first.getId()));

        assertThat(reload(second).getScheduledAt()).isEqualTo(inDays(5, 9));
    }

    @Test
    void deactivatingAVehicle_whileItIsBeingBooked_isRefused() throws Exception {
        Vehicle car = car("WZ 210", owner());

        sentDuring(() -> bookFirst(car, inDays(4, 9), null), () -> act("vehicles", car, "deactivate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_BOOKED"));

        assertThat(this.vehicleRepository.findById(car.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void bookingACar_whileItIsBeingDeactivated_isRefused() throws Exception {
        Vehicle car = car("WZ 211", owner());

        sentDuring(() -> this.vehicleService.deactivate(car.getId()),
                () -> book(this.admin, car, inDays(4, 9), REASON, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_INACTIVE"));

        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();
    }

    @Test
    void deactivatingACustomer_whileTheirCarIsBeingBooked_isRefused() throws Exception {
        Customer customer = customer("Клиент", "Закажан", "074 600 005");
        Vehicle car = car("WZ 220", customer);

        sentDuring(() -> bookFirst(car, inDays(4, 9), null), () -> act("customers", customer, "deactivate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_VEHICLE_BOOKED"));

        assertThat(this.customerRepository.findById(customer.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void bookingACar_whileItsCustomerIsBeingDeactivated_isRefused() throws Exception {
        Customer customer = customer("Клиент", "Незакажан", "074 600 006");
        Vehicle car = car("WZ 221", customer);

        sentDuring(() -> this.customerService.deactivate(customer.getId()),
                () -> book(this.admin, car, inDays(4, 9), REASON, null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"));

        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();
    }

    @Test
    void changingTheOwner_whileTheCarIsBeingBooked_isRefused() throws Exception {
        Customer owner = owner();
        Vehicle car = car("WZ 230", owner);
        Customer buyer = customer("Купувач", "Истовремен", "074 600 002");

        sentDuring(() -> bookFirst(car, inDays(4, 9), null), () -> changeOwner(car, buyer))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_BOOKED"));

        assertThat(this.vehicleRepository.findById(car.getId()).orElseThrow().getOwner().getId())
                .isEqualTo(owner.getId());
    }

    /** As with a walk-in: the booking is for whoever owns the car once the change of owner is saved. */
    @Test
    void bookingACar_whileItsOwnerIsBeingChanged_isForTheNewOwner() throws Exception {
        Vehicle car = car("WZ 231", owner());
        Customer buyer = customer("Купувач", "Закажан", "074 600 007");

        ResultActions answer = sentDuring(
                () -> this.vehicleService.changeOwner(car.getId(), new OwnerChangeDto(buyer.getId())),
                () -> book(this.admin, car, inDays(4, 9), REASON, null)).andExpect(status().isOk());

        assertThat(saved(answer).getCustomer().getId()).isEqualTo(buyer.getId());
    }

    @Test
    void deactivatingAMechanic_whileACarIsBeingBookedForThem_takesThatBookingFromThemToo() throws Exception {
        User leaving = createMechanic("wz.booked", "Закажан Истовремен", PASSWORD);
        Vehicle car = car("WZ 240", owner());

        sentDuring(() -> bookFirst(car, inDays(4, 9), leaving), () -> act("users", leaving, "deactivate"))
                .andExpect(status().isOk());

        assertThat(this.workOrderRepository.findOpenBookingsByVehicle(car)).singleElement()
                .satisfies(booking -> assertThat(booking.getMechanic()).isNull());
    }

    @Test
    void bookingACarForAMechanic_whileTheyAreBeingDeactivated_isRefused() throws Exception {
        User leaving = createMechanic("wz.unbooked", "Незакажан Истовремен", PASSWORD);
        Vehicle car = car("WZ 241", owner());

        sentDuring(() -> this.userService.deactivate(leaving.getId()),
                () -> book(this.admin, car, inDays(4, 9), REASON, leaving))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_INACTIVE"));

        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();
    }

    /** The car is entered as a walk-in in one window, and its booking is marked as arrived in the other. */
    @Test
    void ofAWalkInAndAnArrival_ofTheSameCar_onlyTheFirstCounts() throws Exception {
        Vehicle walkedIn = car("WZ 250", owner());
        WorkOrder booking = booking(walkedIn, inDays(-1, 9));
        sentDuring(() -> this.workOrderService.addWalkIn(this.adminId,
                        new NewWalkInDto(walkedIn.getId(), REASON, null)),
                () -> move(this.admin, booking, BOOKED, OPEN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_IN_SHOP"));
        assertThat(reload(booking).getStatus()).isEqualTo(BOOKED);

        Vehicle arrived = car("WZ 251", owner());
        WorkOrder arriving = booking(arrived, inDays(-1, 9));
        sentDuring(() -> moveTo(arriving, BOOKED, OPEN), () -> walkIn(arrived))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_IN_SHOP"))
                .andExpect(jsonPath("$.details.workOrderId").value(arriving.getId()));
        assertThat(this.workOrderRepository.countByVehicle(arrived)).isEqualTo(1);
    }

    @Test
    void movingABooking_whileItsCarArrives_findsItReadOnly() throws Exception {
        WorkOrder booking = booking(car("WZ 260", owner()), inDays(4, 9));

        sentDuring(() -> moveTo(booking, BOOKED, OPEN), () -> editBooking(this.admin, booking, inDays(5, 9), REASON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_READ_ONLY"));

        assertThat(reload(booking).getScheduledAt()).isEqualTo(inDays(4, 9));
    }

    /** Its time had passed on both screens, but the first one gives it a new time. */
    @Test
    void aNoShow_whileTheBookingIsBeingMovedToALaterDay_isTooEarly() throws Exception {
        WorkOrder booking = booking(car("WZ 261", owner()), inDays(-1, 9));

        sentDuring(() -> this.workOrderService.editBooking(booking.getId(), new BookingDto(inDays(5, 9), REASON)),
                () -> move(this.admin, booking, BOOKED, NO_SHOW))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("NO_SHOW_TOO_EARLY"));

        assertThat(reload(booking).getStatus()).isEqualTo(BOOKED);
    }

    /**
     * Makes the first change and keeps it unsaved while someone else sends the second one. The second one has to wait:
     * if it answers before the first change is saved, the row it depends on isn't locked and the test fails.
     *
     * @return the answer to the second one, which it got once the first change was saved
     */
    private ResultActions sentDuring(Runnable first, Callable<ResultActions> second) throws Exception {
        Future<ResultActions> answer = this.transactionTemplate.execute(transaction -> {
            first.run();
            Future<ResultActions> sent = this.otherPerson.submit(second);
            assertThat(sent).as("the second request waits for the first change")
                    .failsWithin(WAIT_MILLIS, TimeUnit.MILLISECONDS)
                    .withThrowableOfType(TimeoutException.class);
            return sent;
        });
        return answer.get(10, TimeUnit.SECONDS);
    }

    private void moveTo(WorkOrder job, WorkOrderStatus from, WorkOrderStatus to) {
        this.workOrderStatusService.changeStatus(job.getId(), this.adminId, new StatusChangeDto(from, to));
    }

    private void bookFirst(Vehicle car, LocalDateTime scheduledAt, User mechanic) {
        this.workOrderService.addBooking(this.adminId, new NewBookingDto(car.getId(), scheduledAt, REASON,
                mechanic == null ? null : mechanic.getId()));
    }

    private ResultActions walkIn(Vehicle car) throws Exception {
        return send(this.admin, post("/api/work-orders/add"), json("vehicleId", car.getId(), "reason", REASON));
    }

    private WorkOrder readyToComplete(String plate) {
        WorkOrder job = workOrder(car(plate, owner()), IN_PROGRESS, this.mechanic);
        job.setWorkDone("Сменети плочки");
        return this.workOrderRepository.save(job);
    }

    private Customer owner() {
        return customer("Клиент", "Истовремен", "074 600 001");
    }

    private Vehicle car(String plate, Customer owner) {
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }
}
