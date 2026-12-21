package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.BaseEntity;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.repository.PartLineRepository;
import mk.ukim.finki.autocare.repository.WorkOrderRepository;
import mk.ukim.finki.autocare.repository.WorkOrderStatusChangeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Shared setup for the work order API tests, logged in as the admin.
 * <p>
 * A work order saved here gets the status log of its path, as the app would have written it, with any arrival time.
 * So a test can have a car that came in days ago, although its record is created now.
 */
abstract class WorkOrderApiTestSupport extends RecordsApiTestSupport {

    static final String PASSWORD = "lozinka123";

    static final String REASON = "Чука напред лево при кочење";

    @Autowired
    WorkOrderRepository workOrderRepository;

    @Autowired
    WorkOrderStatusChangeRepository statusChangeRepository;

    @Autowired
    PartLineRepository partLineRepository;

    /** An unassigned work order for the car's owner; the car came in an hour ago. */
    WorkOrder workOrder(Vehicle vehicle, WorkOrderStatus status) {
        return workOrder(vehicle, status, null);
    }

    WorkOrder workOrder(Vehicle vehicle, WorkOrderStatus status, User mechanic) {
        return workOrder(vehicle, status, mechanic, now().minus(1, ChronoUnit.HOURS));
    }

    /**
     * A work order in this status, with every step on the way there in its log: the car came in at {@code arrivedAt},
     * and each later step is one minute after the one before.
     */
    WorkOrder workOrder(Vehicle vehicle, WorkOrderStatus status, User mechanic, Instant arrivedAt) {
        List<WorkOrderStatus> path = switch (status) {
            case BOOKED -> List.of(WorkOrderStatus.BOOKED);
            case NO_SHOW -> List.of(WorkOrderStatus.BOOKED, WorkOrderStatus.NO_SHOW);
            case OPEN -> List.of(WorkOrderStatus.OPEN);
            case IN_PROGRESS -> List.of(WorkOrderStatus.OPEN, WorkOrderStatus.IN_PROGRESS);
            case WAITING_FOR_PARTS -> List.of(WorkOrderStatus.OPEN, WorkOrderStatus.IN_PROGRESS,
                    WorkOrderStatus.WAITING_FOR_PARTS);
            case COMPLETED -> List.of(WorkOrderStatus.OPEN, WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.COMPLETED);
            case CANCELLED -> List.of(WorkOrderStatus.OPEN, WorkOrderStatus.CANCELLED);
        };
        WorkOrder workOrder = new WorkOrder(vehicle, vehicle.getOwner(), path.getFirst(), REASON);
        workOrder.setMechanic(mechanic);
        workOrder = this.workOrderRepository.save(workOrder);
        logLine(workOrder, null, path.getFirst(), arrivedAt);
        for (int step = 1; step < path.size(); step++) {
            workOrder = moved(workOrder, path.get(step), arrivedAt.plus(step, ChronoUnit.MINUTES));
        }
        return workOrder;
    }

    /** The work order after one more move at this time, with its log line. Completing also fills in "work done". */
    WorkOrder moved(WorkOrder workOrder, WorkOrderStatus to, Instant at) {
        logLine(workOrder, workOrder.getStatus(), to, at);
        workOrder.setStatus(to);
        if (to == WorkOrderStatus.COMPLETED) {
            workOrder.setWorkDone("Сменети плочки");
            if (workOrder.getCompletedAt() == null) {
                workOrder.setCompletedAt(at);
            }
        }
        return this.workOrderRepository.save(workOrder);
    }

    private void logLine(WorkOrder workOrder, WorkOrderStatus from, WorkOrderStatus to, Instant at) {
        this.statusChangeRepository.save(new WorkOrderStatusChange(workOrder, from, to, adminUser(), at));
    }

    User adminUser() {
        return this.userRepository.findByUsername(ADMIN).orElseThrow();
    }

    /** The work order as it is in the database now. */
    WorkOrder reload(WorkOrder workOrder) {
        return this.workOrderRepository.findById(workOrder.getId()).orElseThrow();
    }

    /** Its status log, oldest line first: "— → OPEN", "OPEN → IN_PROGRESS". */
    List<String> statusLog(WorkOrder workOrder) {
        return logLines(workOrder).stream()
                .map(line -> (line.getFromStatus() == null ? "—" : line.getFromStatus()) + " → " + line.getToStatus())
                .toList();
    }

    List<WorkOrderStatusChange> logLines(WorkOrder workOrder) {
        return this.statusChangeRepository.findByWorkOrderOrderByChangedAtAscIdAsc(workOrder);
    }

    Instant now() {
        return this.clock.instant();
    }

    Instant daysAgo(int days) {
        return now().minus(days, ChronoUnit.DAYS);
    }

    /** When today began in the shop. */
    Instant startOfToday() {
        return LocalDate.now(this.clock).atStartOfDay(this.clock.getZone()).toInstant();
    }

    /** The moment's day in the shop, as the messages write it: "21.12.2026". */
    String day(Instant moment) {
        return DateTimeFormatter.ofPattern("dd.MM.yyyy").format(moment.atZone(this.clock.getZone()));
    }

    MockHttpSession logInAsMechanic(String username, String name) throws Exception {
        createMechanic(username, name, PASSWORD);
        return loginAndGetSession(username, PASSWORD);
    }

    /** A status move, as the board and the work order's page ask for it. */
    ResultActions move(MockHttpSession session, WorkOrder workOrder, WorkOrderStatus from, WorkOrderStatus to)
            throws Exception {
        return send(session, post("/api/work-orders/" + workOrder.getId() + "/status"),
                json("fromStatus", from, "status", to));
    }

    ResultActions open(MockHttpSession session, WorkOrder workOrder) throws Exception {
        return this.mockMvc.perform(get("/api/work-orders/" + workOrder.getId()).session(session));
    }

    /** {@code POST /api/{area}/{id}/{action}} without a body, for example deactivating a customer, as the admin. */
    ResultActions act(String area, BaseEntity entity, String action) throws Exception {
        return send(this.admin, post("/api/" + area + "/" + entity.getId() + "/" + action), "");
    }

    /**
     * The work order's form as its page sends it. The numbers can be anything JSON takes, also what the server refuses.
     *
     * @param parts each one from {@link #part}
     */
    static String form(Object editVersion, Object mileage, String workDone, String notes, String... parts) {
        String fields = json("editVersion", editVersion, "mileageAtIntake", mileage, "workDone", workDone,
                "internalNotes", notes);
        return fields.substring(0, fields.length() - 1) + ", \"parts\": [" + String.join(", ", parts) + "]}";
    }

    /** One part of the form; a new one has no id. */
    static String part(Number id, String name, Object quantity) {
        return json("id", id, "name", name, "quantity", quantity);
    }

    ResultActions edit(MockHttpSession session, WorkOrder workOrder, String form) throws Exception {
        return send(session, put("/api/work-orders/edit/" + workOrder.getId()), form);
    }

    /** Gives the work order to this person, or to nobody. */
    ResultActions assign(MockHttpSession session, WorkOrder workOrder, User mechanic) throws Exception {
        return send(session, post("/api/work-orders/" + workOrder.getId() + "/assign"),
                json("mechanicId", mechanic == null ? null : mechanic.getId()));
    }

    /** The field names of the JSON object at this path, to check that an answer has no others. */
    static Set<String> fields(ResultActions result, String path) throws Exception {
        Map<String, Object> object = read(result, path);
        return object.keySet();
    }

    ResultActions send(MockHttpSession session, MockHttpServletRequestBuilder request, String body) throws Exception {
        return this.mockMvc.perform(withJson(request, body).session(session));
    }
}
