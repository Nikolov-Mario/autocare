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
import java.util.List;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * What work orders change for mechanics, customers and vehicles: deactivating a mechanic unassigns their unfinished
 * jobs; a customer or vehicle with any work order can't be deleted; while a car is in the shop, it and its customer
 * can't be deactivated and its owner can't be changed; and both carry the number of their work orders.
 * <p>
 * Phones in this class start with 0743; plates with WL.
 */
class WorkOrderLinksApiTest extends WorkOrderApiTestSupport {

    @Test
    void deactivatingAMechanic_unassignsTheirUnfinishedWorkOrders_andNothingElse() throws Exception {
        Customer owner = customer("Драган", "Врски", "074 300 001");
        User leaving = createMechanic("wl.leaving", "Заминува Механичар", PASSWORD);
        User colleague = createMechanic("wl.colleague", "Останува Механичар", PASSWORD);
        List<WorkOrder> unfinished = List.of(
                workOrder(car("WL 100", owner), OPEN, leaving),
                workOrder(car("WL 101", owner), IN_PROGRESS, leaving),
                workOrder(car("WL 102", owner), WAITING_FOR_PARTS, leaving));
        WorkOrder completed = workOrder(car("WL 103", owner), COMPLETED, leaving);
        WorkOrder cancelled = workOrder(car("WL 104", owner), CANCELLED, leaving);
        WorkOrder colleagues = workOrder(car("WL 105", owner), IN_PROGRESS, colleague);

        act("users", leaving, "deactivate").andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));

        for (WorkOrder workOrder : unfinished) {
            WorkOrder now = reload(workOrder);
            assertThat(now.getMechanic()).as(workOrder.getStatus().name()).isNull();
            assertThat(now.getStatus()).isEqualTo(workOrder.getStatus());
            assertThat(now.getChangedBy().getId()).isEqualTo(adminUser().getId());
            assertThat(statusLog(workOrder)).as("no log line for it").hasSameSizeAs(path(workOrder.getStatus()));
        }
        assertThat(reload(completed).getMechanic().getId()).isEqualTo(leaving.getId());
        assertThat(reload(cancelled).getMechanic().getId()).isEqualTo(leaving.getId());
        assertThat(reload(colleagues).getMechanic().getId()).isEqualTo(colleague.getId());

        act("users", leaving, "reactivate").andExpect(status().isOk());

        assertThat(reload(unfinished.getFirst()).getMechanic()).as("reactivating doesn't give it back").isNull();
    }

    @Test
    void deactivatingAMechanic_leavesTheirNameOnAReopenedJob_whichTheyCompletedBefore() throws Exception {
        User mechanic = createMechanic("wl.reopened", "Повторно Отворен", PASSWORD);
        WorkOrder done = workOrder(car("WL 110", customer("Драган", "Врски", "074 300 001")), COMPLETED, mechanic,
                daysAgo(12));
        move(this.admin, done, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        act("users", mechanic, "deactivate").andExpect(status().isOk());

        assertThat(reload(done).getMechanic().getId()).isEqualTo(mechanic.getId());
        move(this.admin, done, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        open(this.admin, done).andExpect(jsonPath("$.mechanic.name").value("Повторно Отворен"));
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"BOOKED", "NO_SHOW"}, mode = EnumSource.Mode.EXCLUDE)
    void deletingAVehicle_withAWorkOrderInAnyStatus_isRefused(WorkOrderStatus status) throws Exception {
        Vehicle car = car("WL 200 " + status.ordinal(), customer("Горан", "Бришев", "074 300 002"));
        workOrder(car, status);

        send(this.admin, delete("/api/vehicles/delete/" + car.getId()), "")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_IN_USE"))
                .andExpect(jsonPath("$.message").value("Возилото %s не може да се избрише: има еден сервисен налог. "
                        .formatted(car.getPlate()) + "Можете да го деактивирате."))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.details.vehicleId").value(car.getId()))
                .andExpect(jsonPath("$.details.plate").value(car.getPlate()))
                .andExpect(jsonPath("$.details.workOrderCount").value(1));

        assertThat(this.vehicleRepository.existsById(car.getId())).isTrue();
    }

    @Test
    void deletingACustomer_withVehiclesAndWorkOrders_isRefused_sayingHowManyOfEach() throws Exception {
        Customer customer = customer("Горан", "Двоен", "074 300 003");
        Vehicle first = car("WL 210", customer);
        car("WL 211", customer);
        workOrder(first, COMPLETED);
        workOrder(first, CANCELLED);
        workOrder(first, CANCELLED);

        deleteCustomer(customer)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_IN_USE"))
                .andExpect(jsonPath("$.message").value("Клиентот Горан Двоен не може да се избрише: има 2 возила и "
                        + "3 сервисни налози. Можете да го деактивирате."))
                .andExpect(jsonPath("$.details.customerId").value(customer.getId()))
                .andExpect(jsonPath("$.details.vehicleCount").value(2))
                .andExpect(jsonPath("$.details.workOrderCount").value(3));
    }

    /** A cancelled work order counts too, and so does one for a car that the customer has sold since. */
    @Test
    void deletingACustomer_whoSoldTheirOnlyCar_isRefused_forItsCancelledWorkOrder() throws Exception {
        Customer seller = customer("Горан", "Продавач", "074 300 004");
        Vehicle car = car("WL 212", seller);
        workOrder(car, CANCELLED);
        changeOwner(car, customer("Горан", "Купувач", "074 300 005")).andExpect(status().isOk());

        deleteCustomer(seller)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Клиентот Горан Продавач не може да се избрише: "
                        + "има еден сервисен налог. Можете да го деактивирате."))
                .andExpect(jsonPath("$.details.vehicleCount").value(0));

        assertThat(this.customerRepository.existsById(seller.getId())).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS"})
    void deactivatingAVehicle_inTheShop_isRefused_namingTheWorkOrder(WorkOrderStatus status) throws Exception {
        Vehicle car = car("WL 300 " + status.ordinal(), customer("Горан", "Сервиски", "074 300 006"));
        WorkOrder job = workOrder(car, status);

        act("vehicles", car, "deactivate")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"))
                .andExpect(jsonPath("$.message").value(("Возилото %s не може да се деактивира додека е во сервисот: "
                        + "налог од %s, „%s“ (Чука напред лево при кочење). Прво завршете го или откажете го налогот.")
                        .formatted(car.getPlate(), day(arrival(job)), inMacedonian(status))))
                .andExpect(jsonPath("$.fieldErrors").isEmpty())
                .andExpect(jsonPath("$.details.vehicleId").value(car.getId()))
                .andExpect(jsonPath("$.details.plate").value(car.getPlate()))
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()))
                .andExpect(jsonPath("$.details.status").value(status.name()))
                .andExpect(jsonPath("$.details.inShopCount").value(1));

        assertThat(this.vehicleRepository.findById(car.getId()).orElseThrow().isActive()).isTrue();
    }

    @Test
    void deactivatingAVehicleOrACustomer_withOnlyFinishedWorkOrders_isAllowed() throws Exception {
        Customer customer = customer("Горан", "Завршен", "074 300 007");
        Vehicle car = car("WL 310", customer);
        workOrder(car, COMPLETED);
        workOrder(car, CANCELLED);

        act("vehicles", car, "deactivate").andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.workOrderCount").value(2));
        act("customers", customer, "deactivate").andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.workOrderCount").value(2));
    }

    @Test
    void theMessage_saysTheDayTheCarCameIn_notTheDayTheRecordWasCreated() throws Exception {
        Customer customer = customer("Горан", "Денешен", "074 300 008");
        Vehicle car = car("WL 320", customer);
        workOrder(car, OPEN, null, daysAgo(18));
        String job = "налог од " + day(daysAgo(18)) + ", „Отворен“";

        assertThat(message(act("vehicles", car, "deactivate"))).contains(job);
        assertThat(message(act("customers", customer, "deactivate"))).contains("WL 320, " + job);
        assertThat(message(changeOwner(car, customer("Горан", "Купувач", "074 300 005")))).contains(job);
        assertThat(message(send(this.admin, post("/api/work-orders/add"),
                json("vehicleId", car.getId(), "reason", "Не работи климата")))).contains(job);
    }

    /** As with a booking made long ago: the car that came in last is the newest, whichever record is older. */
    @Test
    void theNewestWorkOrder_isTheOneWhoseCarCameInLast_notTheOneAddedLast() throws Exception {
        Customer customer = customer("Горан", "Најнов", "074 300 009");
        Vehicle car = car("WL 330", customer);
        WorkOrder cameInLast = workOrder(car, IN_PROGRESS, null, daysAgo(1));
        workOrder(car, OPEN, null, daysAgo(9));

        for (ResultActions refusal : List.of(
                act("vehicles", car, "deactivate"),
                act("customers", customer, "deactivate"),
                changeOwner(car, customer("Горан", "Купувач", "074 300 005")))) {
            refusal.andExpect(status().isConflict())
                    .andExpect(jsonPath("$.details.workOrderId").value(cameInLast.getId()))
                    .andExpect(jsonPath("$.details.inShopCount").value(2));
            assertThat(message(refusal)).containsSubsequence("налог од " + day(daysAgo(1)) + ", „Во тек“",
                    "налог од " + day(daysAgo(9)) + ", „Отворен“");
        }
        send(this.admin, post("/api/work-orders/add"), json("vehicleId", car.getId(), "reason", "Не работи климата"))
                .andExpect(jsonPath("$.code").value("VEHICLE_ALREADY_IN_SHOP"))
                .andExpect(jsonPath("$.details.workOrderId").value(cameInLast.getId()));
    }

    @Test
    void deactivatingACustomer_withThreeCarsInTheShop_isRefused_namingAllThree_theNewestFirst() throws Exception {
        Customer customer = customer("Горан", "Тројца", "074 300 010");
        workOrder(car("WL 340", customer), WAITING_FOR_PARTS, null, daysAgo(3));
        workOrder(car("WL 341", customer), IN_PROGRESS, null, daysAgo(2));
        Vehicle newestCar = car("WL 342", customer);
        WorkOrder newest = workOrder(newestCar, OPEN, null, daysAgo(1));
        workOrder(car("WL 343", customer), COMPLETED);

        act("customers", customer, "deactivate")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_VEHICLE_IN_SHOP"))
                .andExpect(jsonPath("$.message").value(("Клиентот Горан Тројца не може да се деактивира додека има "
                        + "возило во сервисот: WL 342, налог од %s, „Отворен“ (Чука напред лево при кочење); "
                        + "WL 341, налог од %s, „Во тек“ (Чука напред лево при кочење); "
                        + "WL 340, налог од %s, „Чека делови“ (Чука напред лево при кочење). "
                        + "Прво завршете ги или откажете ги налозите.")
                        .formatted(day(daysAgo(1)), day(daysAgo(2)), day(daysAgo(3)))))
                .andExpect(jsonPath("$.details.customerId").value(customer.getId()))
                .andExpect(jsonPath("$.details.name").value("Горан Тројца"))
                .andExpect(jsonPath("$.details.vehicleId").value(newestCar.getId()))
                .andExpect(jsonPath("$.details.plate").value("WL 342"))
                .andExpect(jsonPath("$.details.workOrderId").value(newest.getId()))
                .andExpect(jsonPath("$.details.status").value("OPEN"))
                .andExpect(jsonPath("$.details.inShopCount").value(3));

        assertThat(this.customerRepository.findById(customer.getId()).orElseThrow().isActive()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS"})
    void deactivatingACustomer_withACarInTheShop_isRefused_inEveryUnfinishedStatus(WorkOrderStatus status)
            throws Exception {
        Customer customer = customer("Горан", "Статус", "074 301 00" + status.ordinal());
        workOrder(car("WL 35" + status.ordinal(), customer), status);

        act("customers", customer, "deactivate")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CUSTOMER_VEHICLE_IN_SHOP"))
                .andExpect(jsonPath("$.details.status").value(status.name()));
    }

    /** An old job is reopened after the car was sold: it stands in the way of the seller, who it's done for. */
    @Test
    void deactivatingACustomer_goesByWhoTheWorkIsDoneFor_notByWhoOwnsTheCarNow() throws Exception {
        Customer seller = customer("Зоран", "Продал", "074 300 011");
        Customer buyer = customer("Весна", "Купила", "074 300 012");
        Vehicle car = car("WL 360", seller);
        WorkOrder job = workOrder(car, COMPLETED, adminUser(), daysAgo(18));
        changeOwner(car, buyer).andExpect(status().isOk());
        move(this.admin, job, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        act("customers", seller, "deactivate").andExpect(status().isConflict())
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()));
        act("customers", buyer, "deactivate").andExpect(status().isOk());

        move(this.admin, job, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        act("customers", seller, "deactivate").andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource(value = WorkOrderStatus.class, names = {"OPEN", "IN_PROGRESS", "WAITING_FOR_PARTS"})
    void changingTheOwner_ofACarInTheShop_isRefused_andKeepsTheOwner(WorkOrderStatus status) throws Exception {
        Customer owner = customer("Горан", "Сервиски", "074 300 006");
        Vehicle car = car("WL 400 " + status.ordinal(), owner);
        WorkOrder job = workOrder(car, status);

        changeOwner(car, customer("Горан", "Купувач", "074 300 005"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"))
                .andExpect(jsonPath("$.message").value(("Сопственикот на %s не може да се смени додека возилото е во "
                        + "сервисот: налог од %s, „%s“ (Чука напред лево при кочење). Прво завршете го или откажете "
                        + "го налогот.").formatted(car.getPlate(), day(arrival(job)), inMacedonian(status))))
                .andExpect(jsonPath("$.details.workOrderId").value(job.getId()));

        send(this.admin, get("/api/vehicles/" + car.getId()), "")
                .andExpect(jsonPath("$.owner.id").value(owner.getId()));
    }

    @Test
    void changingTheOwner_whileAReopenedOldJobIsUnfinished_isRefused_andWorksOnceItIsCompletedAgain() throws Exception {
        Customer owner = customer("Горан", "Сервиски", "074 300 006");
        Customer buyer = customer("Горан", "Купувач", "074 300 005");
        Vehicle car = car("WL 410", owner);
        WorkOrder job = workOrder(car, COMPLETED, adminUser(), daysAgo(40));
        move(this.admin, job, COMPLETED, IN_PROGRESS).andExpect(status().isOk());

        changeOwner(car, buyer).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"));

        move(this.admin, job, IN_PROGRESS, COMPLETED).andExpect(status().isOk());
        changeOwner(car, buyer).andExpect(status().isOk()).andExpect(jsonPath("$.owner.id").value(buyer.getId()));
        open(this.admin, job).andExpect(jsonPath("$.customer.lastName").value("Сервиски"));
    }

    @Test
    void choosingTheCurrentOwnerAgain_isFineWhileTheCarIsInTheShop() throws Exception {
        Customer owner = customer("Горан", "Сервиски", "074 300 006");
        Vehicle car = car("WL 420", owner);
        workOrder(car, OPEN);

        changeOwner(car, owner).andExpect(status().isOk()).andExpect(jsonPath("$.owner.id").value(owner.getId()));
    }

    /** Whatever is wrong with the new owner, the car being in the shop is said first. */
    @Test
    void changingTheOwner_ofACarInTheShop_isRefusedForThat_beforeAnythingAboutTheNewOwner() throws Exception {
        Vehicle car = car("WL 430", customer("Горан", "Сервиски", "074 300 006"));
        workOrder(car, OPEN);

        changeOwner(car, inactiveCustomer("Горан", "Неактивен", "074 300 013"))
                .andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"));
        send(this.admin, post("/api/vehicles/" + car.getId() + "/change-owner"), json("ownerId", 999999))
                .andExpect(jsonPath("$.code").value("VEHICLE_IN_SHOP"));
    }

    @Test
    void customersAndVehicles_carryTheNumberOfTheirWorkOrders_inListsDetailsAndAfterAChange() throws Exception {
        Customer busy = customer("Горан", "Броев", "074 310 001");
        Customer without = customer("Горан", "Празен", "074 310 002");
        Vehicle used = car("WL 500", busy);
        Vehicle unused = car("WL 501", busy);
        workOrder(used, OPEN);
        workOrder(used, COMPLETED);
        workOrder(used, CANCELLED);

        this.mockMvc.perform(get("/api/customers").param("search", "07431").session(this.admin))
                .andExpect(jsonPath(withId("$.content[%s].workOrderCount", busy)).value(3))
                .andExpect(jsonPath(withId("$.content[%s].workOrderCount", without)).value(0));
        this.mockMvc.perform(get("/api/vehicles").param("search", "WL 50").session(this.admin))
                .andExpect(jsonPath(withId("$.content[%s].workOrderCount", used)).value(3))
                .andExpect(jsonPath(withId("$.content[%s].workOrderCount", unused)).value(0));
        send(this.admin, get("/api/customers/" + busy.getId()), "").andExpect(jsonPath("$.workOrderCount").value(3));
        send(this.admin, get("/api/vehicles/" + used.getId()), "").andExpect(jsonPath("$.workOrderCount").value(3));
        act("customers", busy, "reactivate").andExpect(jsonPath("$.workOrderCount").value(3));
        act("vehicles", used, "reactivate").andExpect(jsonPath("$.workOrderCount").value(3));
    }

    /** For a customer it's the work done for them that counts, so a sold car's work orders stay with the seller. */
    @Test
    void theNumberOfWorkOrders_staysWithTheCustomerTheyWereDoneFor_whenTheCarIsSold() throws Exception {
        Customer seller = customer("Горан", "Стар", "074 300 014");
        Customer buyer = customer("Горан", "Нов", "074 300 015");
        Vehicle car = car("WL 510", seller);
        workOrder(car, COMPLETED);

        changeOwner(car, buyer).andExpect(status().isOk()).andExpect(jsonPath("$.workOrderCount").value(1));

        send(this.admin, get("/api/customers/" + seller.getId()), "")
                .andExpect(jsonPath("$.workOrderCount").value(1))
                .andExpect(jsonPath("$.vehicles").isEmpty());
        send(this.admin, get("/api/customers/" + buyer.getId()), "").andExpect(jsonPath("$.workOrderCount").value(0));
    }

    private Vehicle car(String plate, Customer owner) {
        return vehicle(plate, "Opel", "Astra", 2010, owner);
    }

    private ResultActions changeOwner(Vehicle vehicle, Customer newOwner) throws Exception {
        return send(this.admin, post("/api/vehicles/" + vehicle.getId() + "/change-owner"),
                json("ownerId", newOwner.getId()));
    }

    private ResultActions deleteCustomer(Customer customer) throws Exception {
        return send(this.admin, delete("/api/customers/delete/" + customer.getId()), "");
    }

    private static String message(ResultActions result) throws Exception {
        return read(result, "$.message");
    }

    /** When the car came in, from the first line of the status log. */
    private Instant arrival(WorkOrder workOrder) {
        return logLines(workOrder).getFirst().getChangedAt();
    }

    /** The unfinished statuses a job goes through to get here, itself included. */
    private static List<WorkOrderStatus> path(WorkOrderStatus status) {
        List<WorkOrderStatus> all = List.of(OPEN, IN_PROGRESS, WAITING_FOR_PARTS);
        return all.subList(0, all.indexOf(status) + 1);
    }

    private static String inMacedonian(WorkOrderStatus status) {
        return switch (status) {
            case OPEN -> "Отворен";
            case IN_PROGRESS -> "Во тек";
            case WAITING_FOR_PARTS -> "Чека делови";
            default -> throw new IllegalArgumentException(status.name());
        };
    }
}
