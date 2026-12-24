package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.util.Map;

/**
 * The move exists, but only the admin may make it: what becomes of a booking, cancelling a work order, or reopening a
 * completed one.
 */
public class StatusMoveAdminOnlyException extends ForbiddenException {

    public StatusMoveAdminOnlyException(WorkOrderStatus from, WorkOrderStatus to) {
        super("STATUS_MOVE_ADMIN_ONLY", "Само администраторот може да го смени статусот од „%s“ во „%s“."
                        .formatted(StatusNames.of(from), StatusNames.of(to)),
                Map.of("fromStatus", from, "status", to));
    }
}
