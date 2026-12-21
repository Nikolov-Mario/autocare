package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.time.Instant;

/**
 * One line of a work order's status log.
 *
 * @param fromStatus {@code null} on the first line, written when the work order was created
 * @param changedBy  the name of whoever changed it
 */
public record WorkOrderStatusChangeResponse(
        WorkOrderStatus fromStatus,
        WorkOrderStatus toStatus,
        String changedBy,
        Instant changedAt
) {
    public static WorkOrderStatusChangeResponse from(WorkOrderStatusChange change) {
        return new WorkOrderStatusChangeResponse(change.getFromStatus(), change.getToStatus(),
                change.getChangedBy().getName(), change.getChangedAt());
    }
}
