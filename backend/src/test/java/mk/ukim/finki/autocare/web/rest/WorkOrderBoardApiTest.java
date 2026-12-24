package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The admin's board and a mechanic's own: which work orders are on them, in what order, the filter and the plate
 * search, and what each card shows.
 * <p>
 * All tests share one database, so the admin's board is narrowed by each test's own plates. Phones in this class start
 * with 0741; plates with WB.
 */
class WorkOrderBoardApiTest extends WorkOrderApiTestSupport {

    @Test
    void theBoard_hasTheUnfinishedJobs_andTheOnesCompletedToday_theNewestArrivalFirst() throws Exception {
        WorkOrder open = workOrder(car("WB 100"), OPEN, null, daysAgo(4));
        WorkOrder waiting = workOrder(car("WB 101"), WAITING_FOR_PARTS, null, daysAgo(2));
        WorkOrder completedToday = completed(car("WB 102"), daysAgo(3), now());
        WorkOrder inProgress = workOrder(car("WB 103"), IN_PROGRESS, null, daysAgo(1));
        completed(car("WB 104"), daysAgo(3), startOfToday().minusSeconds(3600));
        workOrder(car("WB 105"), CANCELLED);
        workOrder(car("WB 106"), BOOKED);
        workOrder(car("WB 107"), NO_SHOW);

        board("WB 10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(ids(inProgress, waiting, completedToday, open))))
                .andExpect(jsonPath("$[*].status", contains("IN_PROGRESS", "WAITING_FOR_PARTS", "COMPLETED", "OPEN")));
    }

    @Test
    void completedToday_startsAtMidnightInTheShop() throws Exception {
        WorkOrder atMidnight = completed(car("WB 110"), daysAgo(3), startOfToday());
        completed(car("WB 111"), daysAgo(2), startOfToday().minusMillis(1));

        board("WB 11").andExpect(jsonPath("$[*].id", contains(ids(atMidnight))));
    }

    /** It goes by the last move to Завршен, while the completion date stays the first one. */
    @Test
    void anOldJob_completedAgainToday_isOnTheBoard_inItsPlaceByArrival() throws Exception {
        WorkOrder old = completed(car("WB 120"), daysAgo(18), daysAgo(17));
        WorkOrder recent = workOrder(car("WB 121"), IN_PROGRESS, null, daysAgo(1));
        board("WB 12").andExpect(jsonPath("$[*].id", contains(ids(recent))));

        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        board("WB 12").andExpect(jsonPath("$[*].id", contains(ids(recent, old))));

        move(this.admin, old, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        board("WB 12")
                .andExpect(jsonPath("$[*].id", contains(ids(recent, old))))
                .andExpect(jsonPath("$[1].status").value("COMPLETED"));
        assertThat(reload(old).getCompletedAt()).isBefore(daysAgo(16));

        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        move(this.admin, old, IN_PROGRESS, CANCELLED).andExpect(status().isOk());
        board("WB 12").andExpect(jsonPath("$[*].id", contains(ids(recent))));
    }

    @Test
    void anOldJob_completedAgainYesterday_isNotOnTheBoard() throws Exception {
        WorkOrder old = completed(car("WB 130"), daysAgo(18), daysAgo(17));
        Instant yesterdayEvening = startOfToday().minusSeconds(7200);
        moved(moved(old, IN_PROGRESS, yesterdayEvening.minusSeconds(600)), COMPLETED, yesterdayEvening);

        board("WB 130").andExpect(jsonPath("$", empty()));
    }

    @Test
    void theOrder_isByWhenTheCarCameIn_andForTheSameMomentTheNewerWorkOrderFirst() throws Exception {
        WorkOrder cameInLast = workOrder(car("WB 140"), OPEN, null, daysAgo(1));
        Instant sameMoment = daysAgo(5);
        WorkOrder first = workOrder(car("WB 141"), OPEN, null, sameMoment);
        WorkOrder second = workOrder(car("WB 142"), OPEN, null, sameMoment);

        board("WB 14").andExpect(jsonPath("$[*].id", contains(ids(cameInLast, second, first))));
    }

    @Test
    void theFilter_narrowsToOnePerson_theAdminIncluded_orToUnassigned() throws Exception {
        User mechanic = createMechanic("wb.filter", "Филтер Таблен", PASSWORD);
        WorkOrder mechanics = workOrder(car("WB 150"), IN_PROGRESS, mechanic, daysAgo(1));
        WorkOrder admins = workOrder(car("WB 151"), IN_PROGRESS, adminUser(), daysAgo(2));
        WorkOrder unassigned = workOrder(car("WB 152"), OPEN, null, daysAgo(3));
        WorkOrder completedToday = moved(workOrder(car("WB 153"), IN_PROGRESS, mechanic, daysAgo(4)), COMPLETED, now());

        filtered("WB 15", "mechanicId", mechanic.getId())
                .andExpect(jsonPath("$[*].id", contains(ids(mechanics, completedToday))));
        filtered("WB 15", "mechanicId", adminUser().getId()).andExpect(jsonPath("$[*].id", contains(ids(admins))));
        filtered("WB 15", "unassigned", true).andExpect(jsonPath("$[*].id", contains(ids(unassigned))));
        filtered("WB 15", "unassigned", false)
                .andExpect(jsonPath("$[*].id", contains(ids(mechanics, admins, unassigned, completedToday))));
        filtered("WB 150", "mechanicId", adminUser().getId()).andExpect(jsonPath("$", empty()));
        filtered("WB 15", "mechanicId", 999999).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        this.mockMvc.perform(get("/api/work-orders/board").param("search", "WB 15").param("unassigned", "true")
                        .param("mechanicId", String.valueOf(mechanic.getId())).session(this.admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    /** They are no longer offered in the filter, but a job they completed today still has their name. */
    @Test
    void afterAMechanicIsDeactivated_theirUnfinishedJobsAreUnassigned_andTheCompletedOnesKeepTheirName()
            throws Exception {
        User leaving = createMechanic("wb.leaving", "Заминува Таблен", PASSWORD);
        WorkOrder unfinished = workOrder(car("WB 160"), IN_PROGRESS, leaving, daysAgo(1));
        WorkOrder done = moved(workOrder(car("WB 161"), IN_PROGRESS, leaving, daysAgo(2)), COMPLETED, now());

        act("users", leaving, "deactivate").andExpect(status().isOk());

        filtered("WB 16", "unassigned", true).andExpect(jsonPath("$[*].id", contains(ids(unfinished))));
        filtered("WB 16", "mechanicId", leaving.getId())
                .andExpect(jsonPath("$[*].id", contains(ids(done))))
                .andExpect(jsonPath("$[0].mechanic.name").value("Заминува Таблен"));
    }

    @Test
    void aFilterThatCanNotBeRead_isAnInvalidRequest() throws Exception {
        filtered("", "mechanicId", "Марко").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        filtered("", "unassigned", "можеби").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void theSearch_findsPartOfThePlate_ignoringSpacesDashesAndCase_andNothingElse() throws Exception {
        WorkOrder job = workOrder(car("WB 1787 QX"), OPEN);

        for (String text : new String[]{"wb1787", "WB 1787", "1787-qx", " wb-17 87 q"}) {
            board(text).andExpect(jsonPath("$[*].id", contains(ids(job))));
        }
        for (String text : new String[]{"Таблев", "WB.1787", "WB_1787", "WB%QX", "ЊБ 1787"}) {
            board(text).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        }
    }

    @Test
    void anEmptySearch_showsEveryCard() throws Exception {
        WorkOrder job = workOrder(car("WB 180"), OPEN);

        for (String text : new String[]{"", "  ", " - "}) {
            board(text).andExpect(jsonPath(withId("$[%s].plate", job)).value("WB 180"));
        }
        this.mockMvc.perform(get("/api/work-orders/board").session(this.admin))
                .andExpect(jsonPath(withId("$[%s].plate", job)).value("WB 180"));
    }

    @Test
    void theAdminsCard_showsTheCarTheReasonAndTheMechanic_butNoCustomer() throws Exception {
        User mechanic = createMechanic("wb.card", "Картичка Таблен", PASSWORD);
        workOrder(car("WB 190"), OPEN, null, daysAgo(2));
        workOrder(car("WB 191"), IN_PROGRESS, mechanic, daysAgo(1));

        ResultActions board = board("WB 19")
                .andExpect(jsonPath("$[0].plate").value("WB 191"))
                .andExpect(jsonPath("$[0].make").value("Opel"))
                .andExpect(jsonPath("$[0].model").value("Astra"))
                .andExpect(jsonPath("$[0].reason").value(REASON))
                .andExpect(jsonPath("$[0].mechanic.id").value(mechanic.getId()))
                .andExpect(jsonPath("$[0].mechanic.name").value("Картичка Таблен"))
                .andExpect(jsonPath("$[1].mechanic").isEmpty());

        assertThat(fields(board, "$[0]")).containsExactlyInAnyOrder("id", "status", "plate", "make", "model",
                "reason", "mechanic");
        assertThat(fields(board, "$[0].mechanic")).containsExactlyInAnyOrder("id", "name");
    }

    @Test
    void aMechanicsOwnBoard_hasOnlyTheirCards_withTheCustomersNameAndPhone() throws Exception {
        MockHttpSession session = logInAsMechanic("wb.mine", "Моја Таблен");
        User mechanic = this.userRepository.findByUsername("wb.mine").orElseThrow();
        User colleague = createMechanic("wb.colleague", "Колега Таблен", PASSWORD);
        Vehicle car = car("WB 200");
        WorkOrder waiting = workOrder(car, WAITING_FOR_PARTS, mechanic, daysAgo(3));
        WorkOrder newest = workOrder(car("WB 201"), OPEN, mechanic, daysAgo(1));
        WorkOrder completedToday = moved(workOrder(car("WB 202"), IN_PROGRESS, mechanic, daysAgo(2)), COMPLETED, now());
        moved(workOrder(car("WB 203"), IN_PROGRESS, mechanic, daysAgo(9)), COMPLETED, daysAgo(8));
        workOrder(car("WB 204"), CANCELLED, mechanic);
        workOrder(car("WB 205"), OPEN, colleague);
        workOrder(car("WB 206"), OPEN);

        ResultActions mine = this.mockMvc.perform(get("/api/work-orders/mine").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", contains(ids(newest, completedToday, waiting))))
                .andExpect(jsonPath("$[2].status").value("WAITING_FOR_PARTS"))
                .andExpect(jsonPath("$[2].plate").value("WB 200"))
                .andExpect(jsonPath("$[2].make").value("Opel"))
                .andExpect(jsonPath("$[2].model").value("Astra"))
                .andExpect(jsonPath("$[2].reason").value(REASON))
                .andExpect(jsonPath("$[2].customer.firstName").value("Томе"))
                .andExpect(jsonPath("$[2].customer.lastName").value("Таблев"))
                .andExpect(jsonPath("$[2].customer.phone").value("+38974100001"));

        assertThat(fields(mine, "$[0]")).containsExactlyInAnyOrder("id", "status", "scheduledAt", "plate", "make",
                "model", "reason", "customer");
        assertThat(fields(mine, "$[0].customer")).containsExactlyInAnyOrder("firstName", "lastName", "phone");

        // It has no filter and no search, so sending them changes nothing.
        this.mockMvc.perform(get("/api/work-orders/mine").param("mechanicId", String.valueOf(colleague.getId()))
                        .param("search", "WB 205").param("unassigned", "true").session(session))
                .andExpect(jsonPath("$[*].id", contains(ids(newest, completedToday, waiting))));
    }

    @Test
    void theAdminsOwnBoard_hasTheJobsGivenToTheAdmin() throws Exception {
        WorkOrder own = workOrder(car("WB 210"), OPEN, adminUser());
        WorkOrder someoneElses = workOrder(car("WB 211"), OPEN);

        this.mockMvc.perform(get("/api/work-orders/mine").session(this.admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath(withId("$[%s].plate", own)).value("WB 210"))
                .andExpect(jsonPath(withId("$[%s]", someoneElses)).isEmpty());
    }

    /** An old job, reopened after the car was sold: the mechanic calls the customer it's done for. */
    @Test
    void theCustomerOnACard_isTheOneTheWorkIsDoneFor_notTheCarsNewOwner() throws Exception {
        MockHttpSession session = logInAsMechanic("wb.sold", "Продадено Таблен");
        User mechanic = this.userRepository.findByUsername("wb.sold").orElseThrow();
        Vehicle car = car("WB 220");
        WorkOrder job = completed(car, daysAgo(18), daysAgo(17));
        job.setMechanic(mechanic);
        this.workOrderRepository.save(job);
        Customer buyer = customer("Купувач", "Таблев", "074 100 002");
        send(this.admin, post("/api/vehicles/" + car.getId() + "/change-owner"), json("ownerId", buyer.getId()))
                .andExpect(status().isOk());
        move(this.admin, job, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        this.mockMvc.perform(get("/api/work-orders/mine").session(session))
                .andExpect(jsonPath("$[*].customer.firstName", contains("Томе")));
    }

    private ResultActions board(String search) throws Exception {
        return this.mockMvc.perform(get("/api/work-orders/board").param("search", search).session(this.admin));
    }

    private ResultActions filtered(String search, String filter, Object value) throws Exception {
        return this.mockMvc.perform(get("/api/work-orders/board").param("search", search)
                .param(filter, String.valueOf(value)).session(this.admin));
    }

    /** A job of the admin, whose car came in at one time and that was completed at another. */
    private WorkOrder completed(Vehicle car, Instant arrivedAt, Instant completedAt) {
        WorkOrder job = workOrder(car, IN_PROGRESS, null, arrivedAt);
        job.setMechanic(adminUser());
        return moved(job, COMPLETED, completedAt);
    }

    private Vehicle car(String plate) {
        return vehicle(plate, "Opel", "Astra", 2010, customer("Томе", "Таблев", "074 100 001"));
    }
}
