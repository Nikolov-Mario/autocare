package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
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
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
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
