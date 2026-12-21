package mk.ukim.finki.autocare.bootstrap;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;
import mk.ukim.finki.autocare.model.validation.PhoneRules;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;

/**
 * One demo work order, written down as what happened to it: the car arrives, someone starts, waits for parts,
 * completes. Its status, its completion date and its status log all come from those steps, so they always agree.
 * <p>
 * The vehicle is named by its plate and people by their username, as in the other demo lists. The customer is the
 * vehicle's owner, unless {@link #doneFor} names an earlier one.
 */
final class DemoWorkOrder {

    /** One status the work order came to, when, and who moved it there. */
    private record Step(WorkOrderStatus status, int workingDaysAgo, LocalTime time, String username) {
    }

    private record Part(String name, String quantity) {
    }

    private final String plate;
    private final String reason;
    private final List<Step> steps = new ArrayList<>();
    private final List<Part> parts = new ArrayList<>();
    private String mechanic;
    private String customerPhone;
    private Integer mileage;
    private String workDone;
    private String notes;

    /** The car comes in, and the admin opens a work order for it. */
    DemoWorkOrder(String plate, int workingDaysAgo, String time, String reason) {
        this.plate = plate;
        this.reason = reason;
        step(OPEN, workingDaysAgo, time, DataInitializer.ADMIN_USERNAME);
    }

    DemoWorkOrder mechanic(String username) {
        this.mechanic = username;
        return this;
    }

    /** The customer it was done for, by phone, when the vehicle has another owner by now. */
    DemoWorkOrder doneFor(String phone) {
        this.customerPhone = phone;
        return this;
    }

    DemoWorkOrder mileage(int km) {
        this.mileage = km;
        return this;
    }

    DemoWorkOrder workDone(String text) {
        this.workDone = text;
        return this;
    }

    DemoWorkOrder notes(String text) {
        this.notes = text;
        return this;
    }

    DemoWorkOrder part(String name, String quantity) {
        this.parts.add(new Part(name, quantity));
        return this;
    }

    DemoWorkOrder started(int workingDaysAgo, String time) {
        return step(IN_PROGRESS, workingDaysAgo, time, this.mechanic);
    }

    DemoWorkOrder waiting(int workingDaysAgo, String time) {
        return step(WAITING_FOR_PARTS, workingDaysAgo, time, this.mechanic);
    }

    DemoWorkOrder partsArrived(int workingDaysAgo, String time) {
        return step(IN_PROGRESS, workingDaysAgo, time, this.mechanic);
    }

    DemoWorkOrder completed(int workingDaysAgo, String time) {
        return step(COMPLETED, workingDaysAgo, time, this.mechanic);
    }

    /** The admin reopens it and completes it again. */
    DemoWorkOrder corrected(int workingDaysAgo, String reopenedAt, String completedAt) {
        step(IN_PROGRESS, workingDaysAgo, reopenedAt, DataInitializer.ADMIN_USERNAME);
        return step(COMPLETED, workingDaysAgo, completedAt, DataInitializer.ADMIN_USERNAME);
    }

    DemoWorkOrder cancelled(int workingDaysAgo, String time) {
        return step(CANCELLED, workingDaysAgo, time, DataInitializer.ADMIN_USERNAME);
    }

    private DemoWorkOrder step(WorkOrderStatus status, int workingDaysAgo, String time, String username) {
        this.steps.add(new Step(status, workingDaysAgo, LocalTime.parse(time), username));
        return this;
    }

    WorkOrder toWorkOrder(Map<String, Vehicle> vehiclesByPlate, Map<String, Customer> customersByPhone,
                          Map<String, User> usersByUsername, DemoTimeline timeline) {
        Vehicle vehicle = find(vehiclesByPlate, this.plate, "vehicle");
        Customer customer = this.customerPhone == null
                ? vehicle.getOwner()
                : find(customersByPhone, PhoneRules.normalize(this.customerPhone), "customer");
        WorkOrder workOrder = new WorkOrder(vehicle, customer, this.steps.getLast().status(), this.reason);
        workOrder.setMechanic(this.mechanic == null ? null : find(usersByUsername, this.mechanic, "user"));
        workOrder.setMileageAtIntake(this.mileage);
        workOrder.setWorkDone(this.workDone);
        workOrder.setInternalNotes(this.notes);
        // The first completion counts, also when it was reopened later.
        this.steps.stream().filter(step -> step.status() == COMPLETED).findFirst()
                .ifPresent(step -> workOrder.setCompletedAt(timeline.at(step.workingDaysAgo(), step.time())));
        return workOrder;
    }

    List<PartLine> toParts(WorkOrder workOrder) {
        return this.parts.stream()
                .map(part -> new PartLine(workOrder, part.name(), new BigDecimal(part.quantity())))
                .toList();
    }

    List<WorkOrderStatusChange> toStatusLog(WorkOrder workOrder, Map<String, User> usersByUsername,
                                            DemoTimeline timeline) {
        List<WorkOrderStatusChange> log = new ArrayList<>();
        WorkOrderStatus from = null;
        for (Step step : this.steps) {
            log.add(new WorkOrderStatusChange(workOrder, from, step.status(),
                    find(usersByUsername, step.username(), "user"), timeline.at(step.workingDaysAgo(), step.time())));
            from = step.status();
        }
        return log;
    }

    private <T> T find(Map<String, T> byKey, String key, String what) {
        T found = byKey.get(key);
        if (found == null) {
            throw new IllegalStateException("Demo work order for " + this.plate + ": no " + what + " " + key);
        }
        return found;
    }
}
