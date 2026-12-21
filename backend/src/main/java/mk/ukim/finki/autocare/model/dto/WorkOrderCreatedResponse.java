package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

/** The answer to adding a work order: enough to open its page, which loads the rest. */
public record WorkOrderCreatedResponse(
        Long id,
        WorkOrderStatus status
) {

    public static WorkOrderCreatedResponse from(WorkOrder workOrder) {
        return new WorkOrderCreatedResponse(workOrder.getId(), workOrder.getStatus());
    }
}
