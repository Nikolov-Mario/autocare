package mk.ukim.finki.autocare.web.rest;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The service history of one vehicle: the admin's, with the customer each visit was done for, and the one opened from
 * the plate lookup, which mechanics get too, without them.
 * <p>
 * Phones in this class start with 0717; plates with WH.
 */
class VehicleHistoryApiTest extends WorkOrderApiTestSupport {

    private static final String WITH_CUSTOMER = "/api/vehicles/%d/history";
    private static final String FROM_LOOKUP = "/api/vehicles/lookup/%d/history";

    private User mechanic;
    private MockHttpSession mechanicSession;

    @BeforeEach
    void givenAMechanic() throws Exception {
        this.mechanicSession = logInAsMechanic("wh.mechanic", "Механичар Историјат");
        this.mechanic = this.userRepository.findByUsername("wh.mechanic").orElseThrow();
    }

    @Test
    void theHistory_isTheCarsCompletedVisits_theLastCompletedFirst() throws Exception {
        Vehicle car = car("WH 100");
        WorkOrder middle = completed(car, this.mechanic, daysAgo(50));
        WorkOrder newest = completed(car, adminUser(), daysAgo(3));
        WorkOrder oldest = completed(car, this.mechanic, daysAgo(400));
        completed(car("WH 101"), this.mechanic, daysAgo(20));
        for (WorkOrderStatus status : WorkOrderStatus.values()) {
            if (status != COMPLETED) {
                workOrder(car, status, this.mechanic);
            }
        }

        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].id", contains(ids(newest, middle, oldest))))
                    .andExpect(jsonPath("$.page.totalElements").value(3));
        }
    }

    @Test
    void ofTwoVisitsCompletedAtTheSameMoment_theOneEnteredLaterIsFirst() throws Exception {
        Vehicle car = car("WH 110");
        Instant sameMoment = daysAgo(5);
        WorkOrder first = completed(car, this.mechanic, sameMoment);
        WorkOrder second = completed(car, this.mechanic, sameMoment);

        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(jsonPath("$.content[*].id", contains(ids(second, first))));
        }
    }

    /** Its completion date stays the first one, so a correction doesn't bring an old visit to the top. */
    @Test
    void aReopenedVisit_isNotInTheHistory_andComesBackInItsOldPlace_unlessItIsCancelled() throws Exception {
        Vehicle car = car("WH 120");
        WorkOrder old = completed(car, this.mechanic, Instant.parse("2025-12-03T09:15:00Z"));
        WorkOrder recent = completed(car, this.mechanic, Instant.parse("2025-12-20T09:15:00Z"));

        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(jsonPath("$.content[*].id", contains(ids(recent))));
        }

        move(this.admin, old, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(jsonPath("$.content[*].id", contains(ids(recent, old))))
                    .andExpect(jsonPath("$.content[1].completedAt").value("2025-12-03T09:15:00Z"));
        }

        move(this.admin, old, COMPLETED, IN_PROGRESS).andExpect(status().isOk());
        move(this.admin, old, IN_PROGRESS, CANCELLED).andExpect(status().isOk());
        assertThat(reload(old).getCompletedAt()).as("it still has its date").isNotNull();
        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(jsonPath("$.content[*].id", contains(ids(recent))));
        }
    }

    @Test
    void aVisitThatIsCompletedNow_isOnTop() throws Exception {
        Vehicle car = car("WH 130");
        WorkOrder earlier = completed(car, this.mechanic, daysAgo(2));
        WorkOrder job = workOrder(car, IN_PROGRESS, this.mechanic);
        edit(this.mechanicSession, job, form(0, 152300, "Сменето масло", null)).andExpect(status().isOk());

        move(this.mechanicSession, job, IN_PROGRESS, COMPLETED).andExpect(status().isOk());

        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(jsonPath("$.content[*].id", contains(ids(job, earlier))))
                    .andExpect(jsonPath("$.content[0].workDone").value("Сменето масло"));
        }
    }

    @Test
    void theAdminsEntry_hasEverythingAboutTheVisit_andTheCustomersName() throws Exception {
        Vehicle car = car("WH 140");
        WorkOrder full = fullVisit(car, Instant.parse("2026-05-12T14:30:00Z"));
        completed(car, adminUser(), Instant.parse("2026-02-01T10:00:00Z"));

        ResultActions history = history(this.admin, WITH_CUSTOMER, car)
                .andExpect(jsonPath("$.content[0].id").value(full.getId()))
                .andExpect(jsonPath("$.content[0].completedAt").value("2026-05-12T14:30:00Z"))
                .andExpect(jsonPath("$.content[0].mileageAtIntake").value(152300))
                .andExpect(jsonPath("$.content[0].mechanic.id").value(this.mechanic.getId()))
                .andExpect(jsonPath("$.content[0].mechanic.name").value("Механичар Историјат"))
                .andExpect(jsonPath("$.content[0].reason").value("Чука одзади на нерамен пат"))
                .andExpect(jsonPath("$.content[0].workDone").value("Сменети задни амортизери"))
                .andExpect(jsonPath("$.content[0].internalNotes").value("Делот е половен, нов не се наоѓа"))
                .andExpect(jsonPath("$.content[0].customer.firstName").value("Искра"))
                .andExpect(jsonPath("$.content[0].customer.lastName").value("Историјатова"))
                .andExpect(jsonPath("$.content[1].mileageAtIntake").isEmpty())
                .andExpect(jsonPath("$.content[1].internalNotes").isEmpty())
                .andExpect(jsonPath("$.content[1].parts", empty()));

        for (String entry : new String[]{"$.content[0]", "$.content[1]"}) {
            assertThat(fields(history, entry)).containsExactlyInAnyOrder("id", "completedAt", "mileageAtIntake",
                    "mechanic", "reason", "workDone", "internalNotes", "parts", "customer");
            assertThat(fields(history, entry + ".mechanic")).containsExactlyInAnyOrder("id", "name");
            assertThat(fields(history, entry + ".customer")).as("without the phone")
                    .containsExactlyInAnyOrder("firstName", "lastName");
        }
    }

    /** The parts of all the page's visits are read together, so each one has to end up with its own visit. */
    @Test
    void everyPart_isWithItsOwnVisit_inTheOrderTheyWereEntered() throws Exception {
        Vehicle car = car("WH 150");
        WorkOrder newer = completed(car, this.mechanic, daysAgo(1));
        WorkOrder older = completed(car, this.mechanic, daysAgo(9));
        usedPart(newer, "Филтер за масло", "1");
        usedPart(older, "Плочки", "4");
        usedPart(newer, "Масло 5W-30 (литри)", "4.5");
        usedPart(older, "Дискови", "2");
        usedPart(newer, "Антифриз (литри)", "0.25");

        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(jsonPath("$.content[0].parts[*].name",
                            contains("Филтер за масло", "Масло 5W-30 (литри)", "Антифриз (литри)")))
                    .andExpect(jsonPath("$.content[0].parts[0].quantity").value(1.0))
                    .andExpect(jsonPath("$.content[0].parts[1].quantity").value(4.5))
                    .andExpect(jsonPath("$.content[0].parts[2].quantity").value(0.25))
                    .andExpect(jsonPath("$.content[1].parts[*].name", contains("Плочки", "Дискови")));
            assertThat(fields(history, "$.content[0].parts[0]")).containsExactlyInAnyOrder("id", "name", "quantity");
        }
    }

    /** A mechanic sees the work order's notes for any car, but never the vehicle's own, which can name the owner. */
    @Test
    void aMechanic_getsTheHistoryOfACarTheyNeverWorkedOn_withTheNotes_butNothingAboutTheCustomer() throws Exception {
        Vehicle car = car("WH 160");
        car.setNotes("Сопственичката бара попуст");
        this.vehicleRepository.save(car);
        fullVisit(car, daysAgo(4));
        MockHttpSession stranger = logInAsMechanic("wh.stranger", "Друг Историјат");

        ResultActions history = history(stranger, FROM_LOOKUP, car)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].mechanic.name").value("Механичар Историјат"))
                .andExpect(jsonPath("$.content[0].reason").value("Чука одзади на нерамен пат"))
                .andExpect(jsonPath("$.content[0].internalNotes").value("Делот е половен, нов не се наоѓа"))
                .andExpect(jsonPath("$.content[0].parts[*].name", contains("Амортизер заден")));

        assertThat(fields(history, "$.content[0]")).containsExactlyInAnyOrder("id", "completedAt", "mileageAtIntake",
                "mechanic", "reason", "workDone", "internalNotes", "parts");
        assertThat(body(history)).doesNotContain("Искра", "Историјатова", "71700001", "попуст");
        assertThat(body(history(this.admin, FROM_LOOKUP, car))).as("the admin gets the same from the lookup")
                .isEqualTo(body(history));
    }

    @Test
    void aMechanic_canNotGetTheHistoryWithTheCustomers_notEvenOfACarTheyWorkedOn() throws Exception {
        Vehicle car = car("WH 170");
        completed(car, this.mechanic, daysAgo(4));

        ResultActions refused = history(this.mechanicSession, WITH_CUSTOMER, car)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        assertThat(body(refused)).doesNotContain("Искра");
    }

    @Test
    void afterTheCarIsSold_eachVisitKeepsTheCustomerItWasDoneFor() throws Exception {
        Vehicle car = car("WH 180");
        WorkOrder before = completed(car, this.mechanic, daysAgo(100));
        changeOwner(car, customer("Купувач", "Историјатов", "071 700 002")).andExpect(status().isOk());
        Vehicle sold = this.vehicleRepository.findByPlateKey("WH180").orElseThrow();
        WorkOrder after = completed(sold, this.mechanic, daysAgo(10));

        history(this.admin, WITH_CUSTOMER, car)
                .andExpect(jsonPath("$.content[*].id", contains(ids(after, before))))
                .andExpect(jsonPath("$.content[*].customer.firstName", contains("Купувач", "Искра")));
        assertThat(body(history(this.mechanicSession, FROM_LOOKUP, car))).doesNotContain("Купувач", "Искра");
    }

    /** The car, its owner and the mechanic can all be gone; what was done stays. */
    @Test
    void aDeactivatedCar_hasItsHistoryToo_withTheNameOfAMechanicWhoLeft() throws Exception {
        User left = createMechanic("wh.left", "Замина Историјат", PASSWORD);
        Vehicle car = vehicle("WH 190", "Opel", "Astra", 2010, customer("Неактивен", "Историјатов", "071 700 003"));
        WorkOrder visit = completed(car, left, daysAgo(200));
        act("users", left, "deactivate").andExpect(status().isOk());
        act("vehicles", car, "deactivate").andExpect(status().isOk());
        act("customers", car.getOwner(), "deactivate").andExpect(status().isOk());

        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[*].id", contains(ids(visit))))
                    .andExpect(jsonPath("$.content[0].mechanic.name").value("Замина Историјат"));
        }
    }

    @Test
    void theVisits_come20PerPage_withTheirPartsOnTheSecondPageToo() throws Exception {
        Vehicle car = car("WH 200");
        List<WorkOrder> visits = IntStream.rangeClosed(1, 22)
                .mapToObj(day -> completed(car, this.mechanic, daysAgo(day))).toList();
        visits.forEach(visit -> usedPart(visit, "Дел " + visit.getId(), "1"));

        for (ResultActions first : asEveryoneMaySeeIt(car)) {
            first.andExpect(jsonPath("$.page.size").value(20))
                    .andExpect(jsonPath("$.page.totalElements").value(22))
                    .andExpect(jsonPath("$.page.totalPages").value(2))
                    .andExpect(jsonPath("$.content[*].id",
                            contains(ids(visits.subList(0, 20).toArray(WorkOrder[]::new)))));
        }
        for (ResultActions second : asEveryoneMaySeeIt(car, "page", "1")) {
            second.andExpect(jsonPath("$.content[*].id", contains(ids(visits.get(20), visits.get(21)))))
                    .andExpect(jsonPath("$.content[*].parts[*].name",
                            contains("Дел " + visits.get(20).getId(), "Дел " + visits.get(21).getId())));
        }
    }

    @Test
    void anySort_isRefused_becauseTheLastCompletedIsAlwaysFirst() throws Exception {
        Vehicle car = car("WH 210");

        for (String sort : new String[]{"completedAt", "completedAt,desc", "mileageAtIntake", "id"}) {
            for (ResultActions refused : asEveryoneMaySeeIt(car, "sort", sort)) {
                refused.andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.code").value("SORT_NOT_SUPPORTED"));
            }
        }
    }

    @Test
    void aCarWithoutCompletedVisits_hasAnEmptyPage() throws Exception {
        Vehicle car = car("WH 220");
        workOrder(car, IN_PROGRESS, this.mechanic);

        for (ResultActions history : asEveryoneMaySeeIt(car)) {
            history.andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", empty()))
                    .andExpect(jsonPath("$.page.totalElements").value(0));
        }
    }

    @Test
    void aCarThatDoesNotExist_isNotFound() throws Exception {
        Vehicle unknown = new Vehicle();
        unknown.setId(999999L);

        for (ResultActions history : asEveryoneMaySeeIt(unknown)) {
            history.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("VEHICLE_NOT_FOUND"));
        }
    }

    /** The admin's answer with the customers, and the lookup's for the admin and for a mechanic. */
    private List<ResultActions> asEveryoneMaySeeIt(Vehicle vehicle, String... parameter) throws Exception {
        List<ResultActions> answers = new ArrayList<>();
        answers.add(history(this.admin, WITH_CUSTOMER, vehicle, parameter));
        answers.add(history(this.admin, FROM_LOOKUP, vehicle, parameter));
        answers.add(history(this.mechanicSession, FROM_LOOKUP, vehicle, parameter));
        return answers;
    }

    /** @param parameter a request parameter's name and value, or nothing */
    private ResultActions history(MockHttpSession session, String address, Vehicle vehicle, String... parameter)
            throws Exception {
        MockHttpServletRequestBuilder request = get(address.formatted(vehicle.getId())).session(session);
        if (parameter.length > 0) {
            request.param(parameter[0], parameter[1]);
        }
        return this.mockMvc.perform(request);
    }

    /** A visit where everything that can be entered was entered. */
    private WorkOrder fullVisit(Vehicle car, Instant completedAt) {
        WorkOrder visit = completed(car, this.mechanic, completedAt);
        visit.setReason("Чука одзади на нерамен пат");
        visit.setWorkDone("Сменети задни амортизери");
        visit.setInternalNotes("Делот е половен, нов не се наоѓа");
        visit.setMileageAtIntake(152300);
        visit = this.workOrderRepository.save(visit);
        usedPart(visit, "Амортизер заден", "2");
        return visit;
    }

    private Vehicle car(String plate) {
        Customer owner = customer("Искра", "Историјатова", "071 700 001");
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }
}
