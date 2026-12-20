package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.time.Instant;

/**
 * What a status move changed on a work order. It has no customer data, so the admin and mechanics get the same.
 *
 * @param completedAt when the work was first completed, or {@code null} if it never was
 */
public record WorkOrderStatusResponse(
        Long id,
        WorkOrderStatus status,
        Instant completedAt
) {

    public static WorkOrderStatusResponse from(WorkOrder workOrder) {
        return new WorkOrderStatusResponse(workOrder.getId(), workOrder.getStatus(), workOrder.getCompletedAt());
    }
}
