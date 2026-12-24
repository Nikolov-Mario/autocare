package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The work order's page: what it shows, the one save for work done, parts, mileage and notes, their limits, an edit
 * from an outdated page, assigning the mechanic, and the vehicle's last recorded mileage.
 * <p>
 * Phones in this class start with 0731; plates with WD.
 */
class WorkOrderDetailApiTest extends WorkOrderApiTestSupport {

    private User mechanic;
    private MockHttpSession mechanicSession;

    @BeforeEach
    void givenAMechanic() throws Exception {
        this.mechanicSession = logInAsMechanic("wd.mechanic", "Дејан Детален");
        this.mechanic = this.userRepository.findByUsername("wd.mechanic").orElseThrow();
    }

    @Test
    void thePage_showsTheWholeWorkOrder_theSameToTheAdminAndTheMechanic() throws Exception {
        Customer owner = customer("Јован", "Детален", "073 100 001");
        Vehicle car = vehicle("WD 100", "Volkswagen", "Golf", 2015, "WVWZZZ1KZFW730100", owner, true);
        WorkOrder job = workOrder(car, IN_PROGRESS, this.mechanic);
        edit(this.mechanicSession, job, form(0, 152300, "Сменети плочки", "Клиентот чека",
                part(null, "Плочки", 4), part(null, "Масло 5W-30 (литри)", new BigDecimal("4.5"))))
                .andExpect(status().isOk());

        for (MockHttpSession session : List.of(this.admin, this.mechanicSession)) {
            ResultActions page = open(session, job)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(job.getId()))
                    .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                    .andExpect(jsonPath("$.vehicle.id").value(car.getId()))
                    .andExpect(jsonPath("$.vehicle.plate").value("WD 100"))
                    .andExpect(jsonPath("$.vehicle.make").value("Volkswagen"))
                    .andExpect(jsonPath("$.vehicle.model").value("Golf"))
                    .andExpect(jsonPath("$.vehicle.vin").value("WVWZZZ1KZFW730100"))
                    .andExpect(jsonPath("$.customer.firstName").value("Јован"))
                    .andExpect(jsonPath("$.customer.lastName").value("Детален"))
                    .andExpect(jsonPath("$.customer.phone").value("+38973100001"))
                    .andExpect(jsonPath("$.mechanic.id").value(this.mechanic.getId()))
                    .andExpect(jsonPath("$.mechanic.name").value("Дејан Детален"))
                    .andExpect(jsonPath("$.scheduledAt").isEmpty())
                    .andExpect(jsonPath("$.reason").value(REASON))
                    .andExpect(jsonPath("$.mileageAtIntake").value(152300))
                    .andExpect(jsonPath("$.lastRecordedMileage").isEmpty())
                    .andExpect(jsonPath("$.workDone").value("Сменети плочки"))
                    .andExpect(jsonPath("$.internalNotes").value("Клиентот чека"))
                    .andExpect(jsonPath("$.parts[*].name", contains("Плочки", "Масло 5W-30 (литри)")))
                    .andExpect(jsonPath("$.parts[*].quantity", contains(4.0, 4.5)))
                    .andExpect(jsonPath("$.completedAt").isEmpty())
                    .andExpect(jsonPath("$.statusLog[*].toStatus", contains("OPEN", "IN_PROGRESS")))
                    .andExpect(jsonPath("$.statusLog[0].fromStatus").isEmpty())
                    .andExpect(jsonPath("$.statusLog[1].fromStatus").value("OPEN"))
                    .andExpect(jsonPath("$.statusLog[0].changedBy").value(adminUser().getName()))
                    .andExpect(jsonPath("$.editVersion").value(1));

            assertThat(Instant.parse(read(page, "$.statusLog[0].changedAt")))
                    .isEqualTo(logLines(job).getFirst().getChangedAt());
            assertThat(fields(page, "$")).containsExactlyInAnyOrder("id", "status", "vehicle", "customer", "mechanic",
                    "scheduledAt", "reason", "mileageAtIntake", "lastRecordedMileage", "workDone", "internalNotes",
                    "parts", "completedAt", "statusLog", "editVersion");
            assertThat(fields(page, "$.vehicle")).containsExactlyInAnyOrder("id", "plate", "make", "model", "year",
                    "vin", "fuelType", "active");
            assertThat(fields(page, "$.customer")).containsExactlyInAnyOrder("firstName", "lastName", "phone");
            assertThat(fields(page, "$.mechanic")).containsExactlyInAnyOrder("id", "name");
            assertThat(fields(page, "$.parts[0]")).containsExactlyInAnyOrder("id", "name", "quantity");
            assertThat(fields(page, "$.statusLog[0]"))
                    .containsExactlyInAnyOrder("fromStatus", "toStatus", "changedBy", "changedAt");
        }
    }

    @Test
    void theEdit_savesThePartsAsAWholeList_andAnUnchangedPartKeepsWhoEnteredIt() throws Exception {
        WorkOrder job = workOrder(car("WD 200"), IN_PROGRESS, this.mechanic);
        ResultActions first = edit(this.mechanicSession, job, form(0, null, null, null,
                part(null, "Плочки", 4), part(null, "Дискови", 2), part(null, "Сијаличка", 1)))
                .andExpect(status().isOk());
        Number pads = read(first, "$.parts[0].id");
        Number discs = read(first, "$.parts[1].id");
        Instant padsEntered = savedPart(pads).getChangedAt();

        edit(this.admin, job, form(1, null, null, null,
                part(pads, "Плочки", 4), part(discs, "Дискови", 1), part(null, "Течност", new BigDecimal("0.25"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editVersion").value(2))
                .andExpect(jsonPath("$.parts[*].name", contains("Плочки", "Дискови", "Течност")))
                .andExpect(jsonPath("$.parts[*].quantity", contains(4.0, 1.0, 0.25)))
                .andExpect(jsonPath("$.parts[0].id").value(pads.intValue()))
                .andExpect(jsonPath("$.parts[1].id").value(discs.intValue()));

        assertThat(savedPart(pads).getCreatedBy().getId()).isEqualTo(this.mechanic.getId());
        assertThat(savedPart(pads).getChangedBy().getId()).isEqualTo(this.mechanic.getId());
        assertThat(savedPart(pads).getChangedAt()).isEqualTo(padsEntered);
        assertThat(savedPart(discs).getCreatedBy().getId()).isEqualTo(this.mechanic.getId());
        assertThat(savedPart(discs).getChangedBy().getId()).isEqualTo(adminUser().getId());
        assertThat(this.partLineRepository.findByWorkOrderOrderById(job)).extracting(PartLine::getName)
                .containsExactly("Плочки", "Дискови", "Течност");
    }

    @Test
    void anEmptyForm_emptiesTheFields_andRemovesTheParts() throws Exception {
        WorkOrder job = workOrder(car("WD 210"), WAITING_FOR_PARTS, this.mechanic);
        edit(this.admin, job, form(0, 152300, "Сменети плочки", "Клиентот чека", part(null, "Плочки", 4)))
                .andExpect(status().isOk());

        edit(this.admin, job, form(1, null, "  ", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mileageAtIntake").isEmpty())
                .andExpect(jsonPath("$.workDone").isEmpty())
                .andExpect(jsonPath("$.internalNotes").isEmpty())
                .andExpect(jsonPath("$.parts").isEmpty());
        assertThat(this.partLineRepository.findByWorkOrderOrderById(job)).isEmpty();
    }

    @Test
    void aSaveThatChangesNothing_leavesWhoChangedItLast() throws Exception {
        WorkOrder job = workOrder(car("WD 220"), IN_PROGRESS, this.mechanic);
        edit(this.mechanicSession, job, form(0, 100, "Сменето масло", null)).andExpect(status().isOk());
        Instant changedAt = reload(job).getChangedAt();

        edit(this.admin, job, form(1, 100, "Сменето масло", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editVersion").value(1));

        assertThat(reload(job).getChangedBy().getId()).isEqualTo(this.mechanic.getId());
        assertThat(reload(job).getChangedAt()).isEqualTo(changedAt);
    }

    @Test
    void theQuantity_isAbove0_atMost9999_99_withUpTo2Decimals() throws Exception {
        WorkOrder job = workOrder(car("WD 300"), IN_PROGRESS, this.mechanic);
        String above0 = "Количината мора да биде поголема од 0.";
        String digits = "Количината може да биде најмногу 9999,99, со најмногу 2 децимали.";

        for (String quantity : new String[]{"0", "0.00", "-1"}) {
            assertRefused(job, form(0, null, null, null, part(null, "Плочки", new BigDecimal(quantity))),
                    "parts[0].quantity", above0);
        }
        for (String quantity : new String[]{"1.255", "0.001", "10000", "9999.991"}) {
            assertRefused(job, form(0, null, null, null, part(null, "Плочки", new BigDecimal(quantity))),
                    "parts[0].quantity", digits);
        }
        assertRefused(job, form(0, null, null, null, part(null, "Плочки", null)), "parts[0].quantity",
                "Внесете количина.");

        edit(this.mechanicSession, job, form(0, null, null, null, part(null, "а", new BigDecimal("4.5")),
                part(null, "б", new BigDecimal("0.25")), part(null, "в", new BigDecimal("0.01")),
                part(null, "г", new BigDecimal("9999.99"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parts[*].quantity", contains(4.5, 0.25, 0.01, 9999.99)));
    }

    @Test
    void theMileage_isAWholeNumber_from0To9999999() throws Exception {
        WorkOrder job = workOrder(car("WD 310"), IN_PROGRESS, this.mechanic);

        assertRefused(job, form(0, -1, null, null), "mileageAtIntake", "Километражата не може да биде негативна.");
        for (Object mileage : new Object[]{10_000_000, new BigDecimal("152300.7")}) {
            assertRefused(job, form(0, mileage, null, null), "mileageAtIntake",
                    "Километражата мора да биде цел број, најмногу 9999999 km.");
        }

        edit(this.mechanicSession, job, form(0, 0, null, null))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mileageAtIntake").value(0));
        edit(this.mechanicSession, job, form(1, 9_999_999, null, null))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mileageAtIntake").value(9_999_999));
    }

    @Test
    void everyText_isSavedAtItsLimit_andRefusedOneCharacterOver() throws Exception {
        WorkOrder job = workOrder(car("WD 320"), IN_PROGRESS, this.mechanic);

        assertRefused(job, form(0, null, "р".repeat(2001), null), "workDone",
                "Извршената работа може да има најмногу 2000 знаци.");
        assertRefused(job, form(0, null, null, "з".repeat(2001)), "internalNotes",
                "Забелешките може да имаат најмногу 2000 знаци.");
        assertRefused(job, form(0, null, null, null, part(null, "Плочки", 1), part(null, "д".repeat(101), 1)),
                "parts[1].name", "Името на делот може да има најмногу 100 знаци.");
        assertRefused(job, form(0, null, null, null, part(null, "  ", 1)), "parts[0].name", "Внесете име на делот.");

        edit(this.mechanicSession, job, form(0, null, "р".repeat(2000), "з".repeat(2000),
                part(null, "д".repeat(100), 1))).andExpect(status().isOk());
        assertThat(reload(job).getWorkDone()).hasSize(2000);
        assertThat(reload(job).getInternalNotes()).hasSize(2000);
    }

    /** Without this, a page that forgets to send the parts would remove them all. */
    @Test
    void aFormWithoutTheParts_orWithoutItsVersion_isRefused() throws Exception {
        WorkOrder job = workOrder(car("WD 330"), IN_PROGRESS, this.mechanic);
        edit(this.admin, job, form(0, null, null, null, part(null, "Плочки", 4))).andExpect(status().isOk());

        assertRefused(job, json("editVersion", 1, "workDone", "Сменето масло"), "parts",
                "Недостасува листата на делови.");
        assertRefused(job, form(null, null, null, null), "editVersion",
                "Недостасува верзијата на податоците што се менуваат.");
        send(this.admin, put("/api/work-orders/edit/" + job.getId()), "{\"editVersion\": ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        assertThat(this.partLineRepository.findByWorkOrderOrderById(job)).hasSize(1);
    }

    /** The spec's own example: the admin adds a part while the mechanic still has the page from before it open. */
    @Test
    void anEditFromAnOutdatedPage_isRefused_andSavesNothing() throws Exception {
        WorkOrder job = workOrder(car("WD 400"), IN_PROGRESS, this.mechanic);
        edit(this.admin, job, form(0, null, null, null, part(null, "Плочки", 4))).andExpect(status().isOk());

        edit(this.mechanicSession, job, form(0, 152300, "Сменети плочки", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WORK_ORDER_EDITED"))
                .andExpect(jsonPath("$.message").value("Некој во меѓувреме ги смени податоците на овој налог. "
                        + "Вчитајте го повторно пред да зачувате."))
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()));

        open(this.mechanicSession, job)
                .andExpect(jsonPath("$.workDone").isEmpty())
                .andExpect(jsonPath("$.mileageAtIntake").isEmpty())
                .andExpect(jsonPath("$.parts[*].name", contains("Плочки")))
                .andExpect(jsonPath("$.editVersion").value(1));
    }

    @Test
    void aStatusMoveOrAChangeOfMechanicInBetween_doesNotMakeThePageOutdated() throws Exception {
        WorkOrder job = workOrder(car("WD 410"), OPEN);
        move(this.admin, job, OPEN, IN_PROGRESS).andExpect(status().isOk());
        assign(this.admin, job, this.mechanic).andExpect(status().isOk());

        edit(this.mechanicSession, job, form(0, null, "Сменети плочки", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editVersion").value(1));
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"COMPLETED", "CANCELLED"})
    void aFinishedWorkOrder_isReadOnly_forTheAdminToo(WorkOrderStatus status) throws Exception {
        WorkOrder job = workOrder(car("WD 420 " + status.ordinal()), status, this.mechanic);
        String name = status == COMPLETED ? "Завршен" : "Откажан";

        for (ResultActions refusal : List.of(
                edit(this.admin, job, form(0, null, "Друго", null)),
                edit(this.mechanicSession, job, form(0, null, "Друго", null)),
                assign(this.admin, job, null))) {
            refusal.andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("WORK_ORDER_READ_ONLY"))
                    .andExpect(jsonPath("$.message").value("Налогот е „" + name + "“ и не може да се менува."))
                    .andExpect(jsonPath("$.details.workOrderId").value(job.getId()))
                    .andExpect(jsonPath("$.details.status").value(status.name()));
        }
        assertThat(reload(job).getWorkDone()).isNotEqualTo("Друго");
        assertThat(reload(job).getMechanic().getId()).isEqualTo(this.mechanic.getId());
    }

    @Test
    void aPartOfAnotherWorkOrder_isNotFound_andNothingIsSaved() throws Exception {
        WorkOrder other = workOrder(car("WD 430"), IN_PROGRESS, this.mechanic);
        Number othersPart = read(edit(this.admin, other, form(0, null, null, null, part(null, "Плочки", 4))),
                "$.parts[0].id");
        WorkOrder job = workOrder(car("WD 431"), IN_PROGRESS, this.mechanic);

        edit(this.mechanicSession, job, form(0, null, "Сменети плочки", null,
                part(null, "Дискови", 2), part(othersPart, "Плочки", 1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PART_LINE_NOT_FOUND"))
                .andExpect(jsonPath("$.details.partLineId").value(othersPart.intValue()));

        assertThat(reload(job).getWorkDone()).isNull();
        assertThat(this.partLineRepository.findByWorkOrderOrderById(job)).isEmpty();
        assertThat(savedPart(othersPart).getQuantity()).isEqualByComparingTo("4");
    }

    @Test
    void theAdmin_givesAnUnfinishedJobToSomeoneElse_andTheOldMechanicLosesItAtOnce() throws Exception {
        WorkOrder job = workOrder(car("WD 500"), IN_PROGRESS, this.mechanic);
        User next = createMechanic("wd.next", "Следен Детален", PASSWORD);
        open(this.mechanicSession, job).andExpect(status().isOk());

        assign(this.admin, job, next)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.mechanic.name").value("Следен Детален"))
                .andExpect(jsonPath("$.customer.phone").exists())
                .andExpect(jsonPath("$.statusLog.length()").value(2));

        open(this.mechanicSession, job).andExpect(status().isForbidden());
        assertThat(reload(job).getChangedBy().getId()).isEqualTo(adminUser().getId());
    }

    @Test
    void assigningTheAdmin_orNobody_isAllowed_andNoMechanicInTheRequestMeansNobody() throws Exception {
        WorkOrder job = workOrder(car("WD 510"), IN_PROGRESS, this.mechanic);

        assign(this.admin, job, adminUser()).andExpect(jsonPath("$.mechanic.name").value(adminUser().getName()));
        assign(this.admin, job, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mechanic").isEmpty())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        assign(this.admin, job, this.mechanic).andExpect(status().isOk());
        send(this.admin, post("/api/work-orders/" + job.getId() + "/assign"), "{}").andExpect(status().isOk());

        assertThat(reload(job).getMechanic()).isNull();
    }

    @Test
    void assigningADeactivatedOrUnknownPerson_isRefused() throws Exception {
        WorkOrder job = workOrder(car("WD 520"), OPEN, this.mechanic);
        User left = createMechanic("wd.left", "Замина Детален", PASSWORD);
        act("users", left, "deactivate").andExpect(status().isOk());

        assign(this.admin, job, left)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MECHANIC_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors.mechanicId").exists());
        send(this.admin, post("/api/work-orders/" + job.getId() + "/assign"), json("mechanicId", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));

        assertThat(reload(job).getMechanic().getId()).isEqualTo(this.mechanic.getId());
    }

    @Test
    void theLastRecordedMileage_isTheMostRecentEarlierVisitsThatHasOne() throws Exception {
        Vehicle car = car("WD 600");
        withMileage(workOrder(car, COMPLETED, this.mechanic, daysAgo(300)), 140_000);
        withMileage(workOrder(car, COMPLETED, this.mechanic, daysAgo(90)), 152_300);
        workOrder(car, COMPLETED, this.mechanic, daysAgo(60));
        withMileage(workOrder(car("WD 601"), COMPLETED, this.mechanic, daysAgo(30)), 999);
        WorkOrder now = withMileage(workOrder(car, IN_PROGRESS, this.mechanic), 153_000);

        open(this.admin, now).andExpect(jsonPath("$.lastRecordedMileage").value(152_300));
        open(this.mechanicSession, now).andExpect(jsonPath("$.lastRecordedMileage").value(152_300));
    }

    /** Cancelling is how a visit entered on the wrong car is removed, so its mileage can be another car's. */
    @Test
    void theLastRecordedMileage_skipsCancelledVisits() throws Exception {
        Vehicle car = car("WD 610");
        withMileage(workOrder(car, COMPLETED, this.mechanic, daysAgo(90)), 152_300);
        withMileage(workOrder(car, CANCELLED, this.mechanic, daysAgo(5)), 210_000);

        open(this.admin, workOrder(car, OPEN)).andExpect(jsonPath("$.lastRecordedMileage").value(152_300));
    }

    @Test
    void onAReopenedOldJob_theLaterVisitsDoNotCount() throws Exception {
        Vehicle car = car("WD 620");
        withMileage(workOrder(car, COMPLETED, this.mechanic, daysAgo(200)), 0);
        WorkOrder old = withMileage(workOrder(car, COMPLETED, this.mechanic, daysAgo(100)), 60_000);
        withMileage(workOrder(car, COMPLETED, this.mechanic, daysAgo(10)), 90_000);
        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        open(this.admin, old).andExpect(jsonPath("$.lastRecordedMileage").value(0));
    }

    /** As with a booking made long ago: what counts is when the car came in, not when the record was created. */
    @Test
    void anEarlierVisit_isOneWhoseCarCameInEarlier_whicheverRecordIsOlder() throws Exception {
        Vehicle car = car("WD 630");
        WorkOrder cameInLast = workOrder(car, IN_PROGRESS, this.mechanic, daysAgo(1));
        withMileage(workOrder(car, COMPLETED, this.mechanic, daysAgo(20)), 81_000);

        open(this.admin, cameInLast).andExpect(jsonPath("$.lastRecordedMileage").value(81_000));
    }

    private void assertRefused(WorkOrder job, String form, String field, String message) throws Exception {
        ResultActions refusal = edit(this.admin, job, form)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        // The field names have dots and brackets, for example parts[0].quantity, so they can't be a JSON path.
        Map<String, String> fieldErrors = read(refusal, "$.fieldErrors");
        assertThat(fieldErrors).as(form.length() > 200 ? field : form).containsExactly(Map.entry(field, message));
    }

    private WorkOrder withMileage(WorkOrder workOrder, int mileage) {
        workOrder.setMileageAtIntake(mileage);
        return this.workOrderRepository.save(workOrder);
    }

    private PartLine savedPart(Number id) {
        return this.partLineRepository.findById(id.longValue()).orElseThrow();
    }

    private Vehicle car(String plate) {
        return vehicle(plate, "Opel", "Astra", 2010, customer("Јован", "Возач", "073 100 002"));
    }
}
