package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Walk-ins, the admin's „Нов налог“: what is saved, which cars may come in, who may be given the work, and the reason.
 * <p>
 * Phones in this class start with 0711; plates with WA.
 */
class WalkInApiTest extends WorkOrderApiTestSupport {

    @Test
    void aWalkIn_isSavedAsOpen_forTheOwner_withItsFirstLogLine() throws Exception {
        Customer owner = customer("Петре", "Доаѓа", "071 100 001");
        Vehicle car = car("WA 100", owner);
        User mechanic = createMechanic("wa.mechanic", "Механичар Доаѓање", PASSWORD);
        Instant before = now();

        ResultActions answer = send(this.admin, post("/api/work-orders/add"), json("vehicleId", car.getId(),
                "reason", "  Чука напред лево  ", "mechanicId", mechanic.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"));

        assertThat(fields(answer, "$")).containsExactlyInAnyOrder("id", "status");
        WorkOrder saved = saved(answer);
        assertThat(saved.getVehicle().getId()).isEqualTo(car.getId());
        assertThat(saved.getCustomer().getId()).isEqualTo(owner.getId());
        assertThat(saved.getMechanic().getId()).isEqualTo(mechanic.getId());
        assertThat(saved.getStatus()).isEqualTo(OPEN);
        assertThat(saved.getReason()).isEqualTo("Чука напред лево");
        assertThat(saved.getScheduledAt()).isNull();
        assertThat(saved.getMileageAtIntake()).isNull();
        assertThat(saved.getWorkDone()).isNull();
        assertThat(saved.getInternalNotes()).isNull();
        assertThat(saved.getCompletedAt()).isNull();
        assertThat(saved.getCreatedBy().getId()).isEqualTo(adminUser().getId());
        assertThat(saved.getChangedBy().getId()).isEqualTo(adminUser().getId());

        assertThat(statusLog(saved)).containsExactly("— → OPEN");
        assertThat(logLines(saved).getFirst().getChangedBy().getUsername()).isEqualTo(ADMIN);
        assertThat(logLines(saved).getFirst().getChangedAt()).isBetween(before.minusMillis(1), now().plusMillis(1));
    }

    @Test
    void withoutAMechanic_itIsUnassigned_andTheAdminCanBeChosen() throws Exception {
        Customer owner = customer("Петре", "Доаѓа", "071 100 001");

        assertThat(saved(walkIn(car("WA 110", owner)).andExpect(status().isOk())).getMechanic()).isNull();
        assertThat(saved(walkIn(car("WA 111", owner), adminUser()).andExpect(status().isOk())).getMechanic().getId())
                .isEqualTo(adminUser().getId());
    }

    /** The form only sends the car, the reason and the mechanic; nothing else can be slipped in. */
    @Test
    void aCustomerOrStatusInTheRequest_isIgnored() throws Exception {
        Customer owner = customer("Петре", "Доаѓа", "071 100 001");
        Customer other = customer("Петре", "Друг", "071 100 002");

        ResultActions answer = send(this.admin, post("/api/work-orders/add"),
                json("vehicleId", car("WA 112", owner).getId(), "reason", REASON, "customerId", other.getId(),
                        "status", "COMPLETED")).andExpect(status().isOk());

        assertThat(saved(answer).getCustomer().getId()).isEqualTo(owner.getId());
        assertThat(saved(answer).getStatus()).isEqualTo(OPEN);
    }

    @Test
    void theCustomer_isWhoeverOwnsTheCarNow_andStaysWhenItIsSoldLater() throws Exception {
        Customer first = customer("Петре", "Прв", "071 100 003");
        Customer second = customer("Петре", "Втор", "071 100 004");
        Vehicle car = car("WA 120", first);
        changeOwner(car, second).andExpect(status().isOk());

        WorkOrder job = saved(walkIn(car).andExpect(status().isOk()));
        assertThat(job.getCustomer().getId()).isEqualTo(second.getId());

        move(this.admin, job, OPEN, WorkOrderStatus.CANCELLED).andExpect(status().isOk());
        changeOwner(car, first).andExpect(status().isOk());
        assertThat(reload(job).getCustomer().getId()).isEqualTo(second.getId());
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS"})
    void aCarThatIsInTheShop_canNotComeInAgain_andTheMessageNamesItsJob(WorkOrderStatus status) throws Exception {
        Vehicle car = car("WA 200 " + status.ordinal(), customer("Петре", "Доаѓа", "071 100 001"));
        WorkOrder existing = workOrder(car, status, null, daysAgo(2));
        String name = switch (status) {
            case OPEN -> "Отворен";
            case IN_PROGRESS -> "Во тек";
            default -> "Чека делови";
        };

        walkIn(car)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_IN_SHOP"))
                .andExpect(jsonPath("$.fieldErrors.vehicleId").value(("Возилото %s е веќе во сервисот: налог од %s, "
                        + "„%s“ (Чука напред лево при кочење).").formatted(car.getPlate(), day(daysAgo(2)), name)))
                .andExpect(jsonPath("$.details.vehicleId").value(car.getId()))
                .andExpect(jsonPath("$.details.plate").value(car.getPlate()))
                .andExpect(jsonPath("$.details.workOrderId").value(existing.getId()))
                .andExpect(jsonPath("$.details.status").value(status.name()));

        assertThat(this.workOrderRepository.countByVehicle(car)).isEqualTo(1);
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"BOOKED", "COMPLETED", "CANCELLED", "NO_SHOW"})
    void anEarlierVisitOrABooking_doesNotStopACarFromComingIn(WorkOrderStatus status) throws Exception {
        Vehicle car = car("WA 210 " + status.ordinal(), customer("Петре", "Доаѓа", "071 100 001"));
        workOrder(car, status);

        walkIn(car).andExpect(status().isOk());
    }

    /** The old job and the new one are both unfinished, so the car can't come in until both are finished. */
    @Test
    void aReopenedOldJob_countsAsInTheShopToo() throws Exception {
        Vehicle car = car("WA 220", customer("Петре", "Доаѓа", "071 100 001"));
        WorkOrder old = workOrder(car, COMPLETED, adminUser(), daysAgo(40));
        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        walkIn(car).andExpect(status().isConflict())
                .andExpect(jsonPath("$.details.workOrderId").value(old.getId()));

        move(this.admin, old, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        walkIn(car).andExpect(status().isOk());
    }

    @Test
    void anInactiveVehicle_orAnInactiveCustomersCar_isRefused_untilItIsReactivated() throws Exception {
        Customer owner = customer("Петре", "Неактивен", "071 100 005");
        Vehicle car = car("WA 300", owner);
        act("vehicles", car, "deactivate").andExpect(status().isOk());
        act("customers", owner, "deactivate").andExpect(status().isOk());

        walkIn(car).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.vehicleId")
                        .value("Возилото WA 300 е неактивно. Прво активирајте го повторно."));
        act("vehicles", car, "reactivate").andExpect(status().isOk());
        walkIn(car).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.vehicleId")
                        .value("Клиентот Петре Неактивен е неактивен. Прво активирајте го повторно."));
        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();

        act("customers", owner, "reactivate").andExpect(status().isOk());
        walkIn(car).andExpect(status().isOk());
    }

    @Test
    void aDeactivatedMechanic_orAnUnknownPersonOrVehicle_isRefused_andNothingIsSaved() throws Exception {
        Vehicle car = car("WA 310", customer("Петре", "Доаѓа", "071 100 001"));
        User left = createMechanic("wa.left", "Замина Доаѓање", PASSWORD);
        act("users", left, "deactivate").andExpect(status().isOk());

        walkIn(car, left).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.mechanicId")
                        .value("Механичарот Замина Доаѓање е деактивиран. Изберете друг механичар."))
                .andExpect(jsonPath("$.details.userId").value(left.getId()));
        send(this.admin, post("/api/work-orders/add"),
                json("vehicleId", car.getId(), "reason", REASON, "mechanicId", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.details.userId").value(999999));
        send(this.admin, post("/api/work-orders/add"), json("vehicleId", 999999, "reason", REASON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("VEHICLE_NOT_FOUND"))
                .andExpect(jsonPath("$.details.vehicleId").value(999999));

        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();
    }

    @Test
    void theReason_isRequired_andHasAtMost500Characters_countedAsSent() throws Exception {
        Vehicle car = car("WA 400", customer("Петре", "Доаѓа", "071 100 001"));

        for (String empty : new String[]{null, "", "   "}) {
            withReason(car, empty)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.fieldErrors.reason").value("Внесете причина за доаѓањето."));
        }
        for (String tooLong : new String[]{"ч".repeat(501), "ч".repeat(500) + " "}) {
            withReason(car, tooLong)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.reason").value("Причината може да има најмногу 500 знаци."));
        }
        assertThat(this.workOrderRepository.countByVehicle(car)).isZero();

        assertThat(saved(withReason(car, "ч".repeat(500)).andExpect(status().isOk())).getReason()).hasSize(500);
    }

    @Test
    void aRequestWithoutAVehicle_orThatCanNotBeRead_isRefused() throws Exception {
        send(this.admin, post("/api/work-orders/add"), json("reason", REASON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.vehicleId").value("Изберете возило."));
        for (String unreadable : new String[]{json("vehicleId", "голф", "reason", REASON), "{\"vehicleId\": ", ""}) {
            send(this.admin, post("/api/work-orders/add"), unreadable)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    private ResultActions walkIn(Vehicle car) throws Exception {
        return withReason(car, REASON);
    }

    private ResultActions walkIn(Vehicle car, User mechanic) throws Exception {
        return send(this.admin, post("/api/work-orders/add"),
                json("vehicleId", car.getId(), "reason", REASON, "mechanicId", mechanic.getId()));
    }

    private ResultActions withReason(Vehicle car, String reason) throws Exception {
        return send(this.admin, post("/api/work-orders/add"), json("vehicleId", car.getId(), "reason", reason));
    }

    private ResultActions changeOwner(Vehicle car, Customer newOwner) throws Exception {
        return send(this.admin, post("/api/vehicles/" + car.getId() + "/change-owner"),
                json("ownerId", newOwner.getId()));
    }

    /** The work order that the answer names, as it was saved. */
    private WorkOrder saved(ResultActions answer) throws Exception {
        Number id = read(answer, "$.id");
        return this.workOrderRepository.findById(id.longValue()).orElseThrow();
    }

    private Vehicle car(String plate, Customer owner) {
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }
}
