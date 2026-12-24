package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;

import java.util.Map;

/**
 * A work order's details can be changed only while the car is in the shop and the job isn't finished, and its mechanic
 * also while it's booked. A completed one has to be reopened first.
 */
public class WorkOrderReadOnlyException extends ConflictException {

    public WorkOrderReadOnlyException(WorkOrder workOrder) {
        super("WORK_ORDER_READ_ONLY", "Налогот е „%s“ и не може да се менува."
                        .formatted(StatusNames.of(workOrder.getStatus())),
                Map.of("workOrderId", workOrder.getId(), "status", workOrder.getStatus()));
    }
}
