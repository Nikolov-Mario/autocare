package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The status moves through the API: every row of the state machine for an allowed and a refused role, what completing
 * and reopening need, and the status log. All the other pairs of statuses are in {@code WorkOrderStatusServiceTest}.
 * <p>
 * Phones in this class start with 0721; plates with WS.
 */
class WorkOrderStatusApiTest extends WorkOrderApiTestSupport {

    private User mechanic;
    private MockHttpSession mechanicSession;
    private MockHttpSession otherSession;

    @BeforeEach
    void givenTwoMechanics() throws Exception {
        this.mechanicSession = logInAsMechanic("ws.mechanic", "Дарко Статусен");
        this.otherSession = logInAsMechanic("ws.other", "Друг Статусен");
        this.mechanic = this.userRepository.findByUsername("ws.mechanic").orElseThrow();
    }

    /**
     * The booked and the in-shop table of the business spec; the last column says whether the assigned mechanic may
     * make the move. The bookings here were for an hour ago, so they can be no-shows.
     */
    @ParameterizedTest
    @CsvSource({
            "BOOKED, OPEN, false",
            "BOOKED, CANCELLED, false",
            "BOOKED, NO_SHOW, false",
            "OPEN, IN_PROGRESS, true",
            "IN_PROGRESS, WAITING_FOR_PARTS, true",
            "WAITING_FOR_PARTS, IN_PROGRESS, true",
            "IN_PROGRESS, COMPLETED, true",
            "OPEN, CANCELLED, false",
            "IN_PROGRESS, CANCELLED, false",
            "WAITING_FOR_PARTS, CANCELLED, false",
            "COMPLETED, IN_PROGRESS, false"})
    void everyRowOfTheTable_isAllowedAndRefusedForTheRightPeople(WorkOrderStatus from, WorkOrderStatus to,
                                                                boolean mechanicMay) throws Exception {
        String plate = "WS " + from.ordinal() + to.ordinal();
        WorkOrder admins = ready(plate + " A", from);
        WorkOrder mechanics = ready(plate + " B", from);

        move(this.otherSession, mechanics, from, to)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_NOT_ASSIGNED_TO_YOU"));
        assertThat(reload(mechanics).getStatus()).isEqualTo(from);

        ResultActions byTheMechanic = move(this.mechanicSession, mechanics, from, to);
        if (mechanicMay) {
            byTheMechanic.andExpect(status().isOk()).andExpect(jsonPath("$.status").value(to.name()));
            assertThat(reload(mechanics).getStatus()).isEqualTo(to);
        } else {
            byTheMechanic.andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("STATUS_MOVE_ADMIN_ONLY"))
                    .andExpect(jsonPath("$.details.fromStatus").value(from.name()))
                    .andExpect(jsonPath("$.details.status").value(to.name()));
            assertThat(reload(mechanics).getStatus()).isEqualTo(from);
        }

        move(this.admin, admins, from, to).andExpect(status().isOk()).andExpect(jsonPath("$.status").value(to.name()));
        assertThat(reload(admins).getStatus()).isEqualTo(to);
        assertThat(reload(admins).getChangedBy().getId()).isEqualTo(adminUser().getId());
    }

    @Test
    void theWholePath_writesOneLogLineForEachMove_withWhoAndWhen() throws Exception {
        WorkOrder job = workOrder(car("WS 100"), OPEN, this.mechanic);
        Instant before = now();

        move(this.mechanicSession, job, OPEN, IN_PROGRESS).andExpect(status().isOk());
        move(this.mechanicSession, job, IN_PROGRESS, WAITING_FOR_PARTS).andExpect(status().isOk());
        move(this.admin, job, WAITING_FOR_PARTS, IN_PROGRESS).andExpect(status().isOk());
        edit(this.mechanicSession, job, form(0, null, "Сменети плочки", null)).andExpect(status().isOk());
        move(this.mechanicSession, job, IN_PROGRESS, COMPLETED).andExpect(status().isOk());

        assertThat(statusLog(job)).containsExactly("— → OPEN", "OPEN → IN_PROGRESS",
                "IN_PROGRESS → WAITING_FOR_PARTS", "WAITING_FOR_PARTS → IN_PROGRESS", "IN_PROGRESS → COMPLETED");
        assertThat(logLines(job)).extracting(line -> line.getChangedBy().getUsername())
                .containsExactly(ADMIN, "ws.mechanic", "ws.mechanic", ADMIN, "ws.mechanic");
        assertThat(logLines(job).stream().skip(1)).extracting(WorkOrderStatusChange::getChangedAt)
                .allSatisfy(at -> assertThat(at).isBetween(before.minusMillis(1), now().plusMillis(1)));
    }

    @Test
    void theAnswer_hasOnlyWhatChanged() throws Exception {
        WorkOrder job = workOrder(car("WS 110"), OPEN, this.mechanic);

        ResultActions answer = move(this.mechanicSession, job, OPEN, IN_PROGRESS)
                .andExpect(jsonPath("$.id").value(job.getId()))
                .andExpect(jsonPath("$.completedAt").isEmpty());

        assertThat(fields(answer, "$")).containsExactlyInAnyOrder("id", "status", "completedAt");
    }

    /** Completed twelve days ago, and corrected today: it keeps its place in the car's history. */
    @Test
    void aReopenedJob_keepsItsMechanicAndFirstCompletionDate_whenItIsCompletedAgain() throws Exception {
        WorkOrder job = workOrder(car("WS 120"), COMPLETED, this.mechanic, daysAgo(12));
        Instant firstCompleted = reload(job).getCompletedAt();

        move(this.admin, job, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        assertThat(reload(job).getMechanic().getId()).isEqualTo(this.mechanic.getId());
        ResultActions completedAgain = move(this.mechanicSession, job, IN_PROGRESS, COMPLETED).andExpect(status().isOk());

        assertThat(reload(job).getCompletedAt()).isEqualTo(firstCompleted);
        assertThat(Instant.parse(read(completedAgain, "$.completedAt"))).isEqualTo(firstCompleted);
        assertThat(statusLog(job)).endsWith("COMPLETED → IN_PROGRESS", "IN_PROGRESS → COMPLETED");
    }

    @Test
    void reopening_aJobOfADeactivatedMechanic_keepsTheirName() throws Exception {
        User left = createMechanic("ws.left", "Замина Статусен", PASSWORD);
        WorkOrder job = workOrder(car("WS 121"), COMPLETED, left, daysAgo(12));
        act("users", left, "deactivate").andExpect(status().isOk());

        move(this.admin, job, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        open(this.admin, job).andExpect(jsonPath("$.mechanic.name").value("Замина Статусен"));
    }

    @Test
    void complete_withoutWorkDone_thenWithoutAMechanic_isRefused_underTheMissingField() throws Exception {
        WorkOrder job = workOrder(car("WS 130"), IN_PROGRESS);

        move(this.admin, job, IN_PROGRESS, COMPLETED)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_DONE_REQUIRED"))
                .andExpect(jsonPath("$.fieldErrors.workDone")
                        .value("Внесете ја извршената работа пред да го завршите налогот."));

        edit(this.admin, job, form(0, null, "Сменети плочки", null)).andExpect(status().isOk());
        move(this.admin, job, IN_PROGRESS, COMPLETED)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_REQUIRED"))
                .andExpect(jsonPath("$.fieldErrors.mechanicId").value("Доделете механичар пред да го завршите налогот."));
        assertThat(statusLog(job)).containsExactly("— → OPEN", "OPEN → IN_PROGRESS");

        assign(this.admin, job, adminUser()).andExpect(status().isOk());
        move(this.admin, job, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
    }

    @Test
    void reopen_whileTheVehicleOrTheCustomerIsInactive_isRefused_untilTheyAreReactivated() throws Exception {
        Customer owner = customer("Дарко", "Неактивен", "072 100 002");
        Vehicle car = vehicle("WS 140", "Opel", "Astra", 2010, owner);
        WorkOrder job = workOrder(car, COMPLETED, this.mechanic);
        act("vehicles", car, "deactivate").andExpect(status().isOk());
        act("customers", owner, "deactivate").andExpect(status().isOk());

        move(this.admin, job, COMPLETED, IN_PROGRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_INACTIVE"))
                .andExpect(jsonPath("$.details.plate").value("WS 140"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());

        act("vehicles", car, "reactivate").andExpect(status().isOk());
        move(this.admin, job, COMPLETED, IN_PROGRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"))
                .andExpect(jsonPath("$.details.name").value("Дарко Неактивен"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
        assertThat(reload(job).getStatus()).isEqualTo(COMPLETED);

        act("customers", owner, "reactivate").andExpect(status().isOk());
        move(this.admin, job, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
    }

    @Test
    void anOldJob_canBeReopened_whileTheCarIsInTheShopWithANewOne() throws Exception {
        Vehicle car = car("WS 150");
        WorkOrder old = workOrder(car, COMPLETED, this.mechanic, daysAgo(40));
        WorkOrder current = workOrder(car, OPEN);

        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        assertThat(reload(old).getStatus()).isEqualTo(IN_PROGRESS);
        assertThat(reload(current).getStatus()).isEqualTo(OPEN);
    }

    @Test
    void aReopenedJob_canBeCancelled_andThenItIsFinal() throws Exception {
        WorkOrder job = workOrder(car("WS 160"), COMPLETED, this.mechanic, daysAgo(3));

        move(this.admin, job, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        move(this.admin, job, IN_PROGRESS, CANCELLED).andExpect(status().isOk());

        move(this.admin, job, CANCELLED, IN_PROGRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STATUS_MOVE_NOT_ALLOWED"))
                .andExpect(jsonPath("$.message").value("Статусот не може да се смени од „Откажан“ во „Во тек“."));
    }

    /** The board still shows Чека делови, but the job has been completed since. */
    @Test
    void aMoveFromAnOutdatedBoard_isRefused_withTheStatusNow_andReopensNothing() throws Exception {
        WorkOrder job = workOrder(car("WS 170"), COMPLETED, this.mechanic);

        move(this.admin, job, WAITING_FOR_PARTS, IN_PROGRESS)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_STATUS_CHANGED"))
                .andExpect(jsonPath("$.message").value("Некој во меѓувреме го смени статусот на овој налог: "
                        + "сега е „Завршен“. Освежете ја страницата."))
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()))
                .andExpect(jsonPath("$.details.status").value("COMPLETED"));

        assertThat(reload(job).getStatus()).isEqualTo(COMPLETED);
        assertThat(statusLog(job)).hasSize(3);
    }

    @Test
    void aRequestThatCanNotBeRead_orMissesAStatus_isRefused() throws Exception {
        WorkOrder job = workOrder(car("WS 180"), OPEN);
        String address = "/api/work-orders/" + job.getId() + "/status";

        send(this.admin, post(address), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.fromStatus").value("Недостасува статусот од кој се менува."))
                .andExpect(jsonPath("$.fieldErrors.status").value("Изберете статус."));
        for (String unreadable : new String[]{json("fromStatus", "OPEN", "status", "FINISHED"), "{\"status\": ", ""}) {
            send(this.admin, post(address), unreadable)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
        assertThat(reload(job).getStatus()).isEqualTo(OPEN);
    }

    /** A work order this mechanic could make the move on, with "work done" filled in for completing. */
    private WorkOrder ready(String plate, WorkOrderStatus status) {
        WorkOrder workOrder = workOrder(car(plate), status, this.mechanic);
        workOrder.setWorkDone("Сменети плочки");
        return this.workOrderRepository.save(workOrder);
    }

    private Vehicle car(String plate) {
        return vehicle(plate, "Opel", "Astra", 2010, customer("Дарко", "Возач", "072 100 001"));
    }
}
