package mk.ukim.finki.autocare.web.rest;

import com.jayway.jsonpath.JsonPath;
import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/**
 * Who may call the work orders API, the dashboard and the service history. A mechanic works only on their own work
 * orders, and sees the customer's name and phone there but nothing else about them. The board, the week calendar,
 * walk-ins, bookings, assigning, the two form lists, the dashboard and the history with customers are the admin's. The
 * history opened from the plate lookup is for both.
 * <p>
 * Phones in this class start with 0745; plates with WX.
 */
class WorkOrderAccessApiTest extends WorkOrderApiTestSupport {

    /** What a mechanic never gets, not even on their own work order. */
    private static final List<String> ONLY_FOR_THE_ADMIN = List.of("skriena@mail.mk", "ул. Затворена 9",
            "Клиентот доцни со плаќање", "Сопственикот бара попуст");

    private MockHttpSession mechanicSession;
    private Vehicle car;
    private WorkOrder own;
    private WorkOrder ownBooking;
    private WorkOrder colleagues;
    private WorkOrder unassigned;

    @BeforeEach
    void givenAMechanicWithOneWorkOrder_aColleaguesAndAnUnassignedOne() throws Exception {
        Customer owner = customer("Никита", "Приватен", "074 500 001");
        if (owner.getEmail() == null) {
            owner.setEmail("skriena@mail.mk");
            owner.setAddress("ул. Затворена 9");
            owner.setNotes("Клиентот доцни со плаќање");
            owner = this.customerRepository.save(owner);
        }
        this.car = vehicle("WX 100", "Opel", "Astra", 2010, owner);
        if (this.car.getNotes() == null) {
            this.car.setNotes("Сопственикот бара попуст");
            this.car = this.vehicleRepository.save(this.car);
        }
        this.mechanicSession = logInAsMechanic("wx.mechanic", "Механичар Приватен");
        User mechanic = this.userRepository.findByUsername("wx.mechanic").orElseThrow();
        User colleague = createMechanic("wx.colleague", "Колега Приватен", PASSWORD);
        this.own = workOrder(this.car, IN_PROGRESS, mechanic);
        this.ownBooking = booking(this.car, inDays(-1, 9), mechanic);
        this.colleagues = workOrder(this.car, IN_PROGRESS, colleague);
        this.unassigned = workOrder(this.car, OPEN);
    }

    @Test
    void aMechanic_getsForbiddenOnTheAdminsCalls_andNothingChanges() throws Exception {
        long workOrders = this.workOrderRepository.countByVehicle(this.car);

        for (MvcResult result : adminsCalls(this.mechanicSession)) {
            assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(403);
            assertThat(code(result)).as(describe(result)).isEqualTo("FORBIDDEN");
        }

        assertThat(this.workOrderRepository.countByVehicle(this.car)).isEqualTo(workOrders);
        assertThat(reload(this.own).getMechanic()).isNotNull();
        assertThat(reload(this.ownBooking).getScheduledAt()).isEqualTo(inDays(-1, 9));
    }

    /** A colleague's and an unassigned one get the same answer, which says nothing about the work order. */
    @Test
    void aMechanic_canNotOpenEditOrMoveAnyoneElsesWorkOrder() throws Exception {
        List<String> answers = new ArrayList<>();
        for (WorkOrder notTheirs : List.of(this.colleagues, this.unassigned)) {
            for (MvcResult result : callsOn(notTheirs, this.mechanicSession)) {
                assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(403);
                assertThat(code(result)).as(describe(result)).isEqualTo("WORK_ORDER_NOT_ASSIGNED_TO_YOU");
                answers.add(body(result));
            }
            assertThat(reload(notTheirs).getStatus()).isEqualTo(notTheirs.getStatus());
            assertThat(reload(notTheirs).getWorkDone()).isNull();
        }
        assertThat(answers).hasSize(6).containsOnly(answers.getFirst());
    }

    @Test
    void aMechanic_mayOpenEditAndMoveTheirOwnWorkOrder() throws Exception {
        for (MvcResult result : callsOn(this.own, this.mechanicSession)) {
            assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(200);
        }
    }

    @Test
    void aMechanicsAnswers_haveTheCustomersNameAndPhone_andNothingElseAboutThem() throws Exception {
        List<MvcResult> results = new ArrayList<>(callsOn(this.own, this.mechanicSession));
        results.add(perform(get("/api/work-orders/mine"), this.mechanicSession));
        results.addAll(callsOn(this.ownBooking, this.mechanicSession));
        results.addAll(callsOn(this.colleagues, this.mechanicSession));
        results.add(lookupHistory(this.mechanicSession));
        results.addAll(adminsCalls(this.mechanicSession));

        assertThat(body(results.getFirst())).contains("Никита", "Приватен", "+38974500001");
        for (MvcResult result : results) {
            assertThat(body(result)).as(describe(result)).doesNotContain(ONLY_FOR_THE_ADMIN)
                    .doesNotContain("\"email\"", "\"address\"", "\"notes\"", "\"owner\"", "\"customerId\"");
        }
    }

    @Test
    void theAdminsVehicleAndCustomer_doCarryThoseDetails_soTheCheckAboveCanFail() throws Exception {
        String both = body(perform(get("/api/vehicles/" + this.car.getId()), this.admin))
                + body(perform(get("/api/customers/" + this.car.getOwner().getId()), this.admin));

        assertThat(both).contains(ONLY_FOR_THE_ADMIN);
    }

    @Test
    void withoutALogin_everyCallAnswers401() throws Exception {
        for (MvcResult result : everyCall(null)) {
            assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(401);
            assertThat(code(result)).as(describe(result)).isEqualTo("UNAUTHORIZED");
        }
    }

    @Test
    void theAdmin_withoutSecurityQuestions_getsTheSetupRefusalOnEveryCall() throws Exception {
        clearAdminQuestions();
        try {
            for (MvcResult result : everyCall(loginAndGetSession(ADMIN, ADMIN_PASSWORD))) {
                assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(403);
                assertThat(code(result)).as(describe(result)).isEqualTo("SECURITY_QUESTIONS_REQUIRED");
            }
        } finally {
            adminHasSecurityQuestions();
        }
    }

    @Test
    void aChangeWithoutTheCsrfToken_isRefused() throws Exception {
        String id = String.valueOf(this.own.getId());
        for (MockHttpServletRequestBuilder request : List.of(
                post("/api/work-orders/add").content(json("vehicleId", this.car.getId(), "reason", REASON)),
                put("/api/work-orders/edit/" + id).content(form(0, null, "Сменето масло", null)),
                post("/api/work-orders/" + id + "/assign").content("{}"),
                post("/api/work-orders/bookings/add").content(newBooking()),
                put("/api/work-orders/bookings/edit/" + this.ownBooking.getId()).content(movedBooking()),
                post("/api/work-orders/" + id + "/status")
                        .content(json("fromStatus", "IN_PROGRESS", "status", "CANCELLED")))) {
            MvcResult result = perform(request.contentType(MediaType.APPLICATION_JSON), this.admin);

            assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(403);
            assertThat(code(result)).as(describe(result)).isEqualTo("CSRF_TOKEN_INVALID");
        }
        assertThat(reload(this.own).getStatus()).isEqualTo(IN_PROGRESS);
        assertThat(reload(this.own).getMechanic()).isNotNull();
        assertThat(reload(this.own).getWorkDone()).isNull();
        assertThat(reload(this.ownBooking).getScheduledAt()).isEqualTo(inDays(-1, 9));
    }

    @Test
    void anUnknownWorkOrder_isNotFound_onEveryCallThatTakesOne() throws Exception {
        WorkOrder unknown = new WorkOrder();
        unknown.setId(999999L);
        unknown.setStatus(OPEN);
        List<MvcResult> results = new ArrayList<>(callsOn(unknown, this.admin));
        results.addAll(callsOn(unknown, this.mechanicSession));
        results.add(perform(withJson(post("/api/work-orders/999999/assign"), "{}"), this.admin));
        results.add(perform(withJson(put("/api/work-orders/bookings/edit/999999"), movedBooking()), this.admin));

        for (MvcResult result : results) {
            assertThat(result.getResponse().getStatus()).as(describe(result)).isEqualTo(404);
            assertThat(code(result)).as(describe(result)).isEqualTo("WORK_ORDER_NOT_FOUND");
            assertThat(JsonPath.<Integer>read(body(result), "$.details.workOrderId")).isEqualTo(999999);
        }
    }

    /** Opening, editing and starting a work order, or sending it to wait for parts. */
    private List<MvcResult> callsOn(WorkOrder workOrder, MockHttpSession session) throws Exception {
        String to = workOrder.getStatus() == OPEN ? "IN_PROGRESS" : "WAITING_FOR_PARTS";
        return List.of(
                perform(get("/api/work-orders/" + workOrder.getId()), session),
                perform(withJson(put("/api/work-orders/edit/" + workOrder.getId()),
                        form(0, null, "Сменети плочки", null)), session),
                perform(withJson(post("/api/work-orders/" + workOrder.getId() + "/status"),
                        json("fromStatus", workOrder.getStatus(), "status", to)), session));
    }

    private List<MvcResult> adminsCalls(MockHttpSession session) throws Exception {
        return List.of(
                perform(get("/api/work-orders/board"), session),
                perform(withJson(post("/api/work-orders/add"),
                        json("vehicleId", this.car.getId(), "reason", REASON)), session),
                perform(withJson(post("/api/work-orders/" + this.own.getId() + "/assign"), "{}"), session),
                perform(get("/api/work-orders/bookings?week=2026-12-24"), session),
                perform(withJson(post("/api/work-orders/bookings/add"), newBooking()), session),
                perform(withJson(put("/api/work-orders/bookings/edit/" + this.ownBooking.getId()),
                        movedBooking()), session),
                perform(get("/api/vehicles/for-work-order"), session),
                perform(get("/api/users/assignable"), session),
                perform(get("/api/dashboard"), session),
                perform(get("/api/vehicles/" + this.car.getId() + "/history"), session),
                perform(get("/api/history"), session),
                perform(get("/api/users/staff"), session));
    }

    private MvcResult lookupHistory(MockHttpSession session) throws Exception {
        return perform(get("/api/vehicles/lookup/" + this.car.getId() + "/history"), session);
    }

    private String newBooking() {
        return json("vehicleId", this.car.getId(), "scheduledAt", inDays(4, 9), "reason", REASON);
    }

    /** The booking's form, with another time than it has. */
    private String movedBooking() {
        return json("scheduledAt", inDays(4, 9), "reason", REASON);
    }

    private List<MvcResult> everyCall(MockHttpSession session) throws Exception {
        List<MvcResult> results = new ArrayList<>(adminsCalls(session));
        results.addAll(callsOn(this.own, session));
        results.add(perform(get("/api/work-orders/mine"), session));
        results.add(lookupHistory(session));
        return results;
    }

    private MvcResult perform(MockHttpServletRequestBuilder request, MockHttpSession session) throws Exception {
        if (session != null) {
            request.session(session);
        }
        return this.mockMvc.perform(request).andReturn();
    }

    private static String code(MvcResult result) throws Exception {
        return JsonPath.read(body(result), "$.code");
    }

    private static String describe(MvcResult result) {
        return result.getRequest().getMethod() + " " + result.getRequest().getRequestURI();
    }
}
