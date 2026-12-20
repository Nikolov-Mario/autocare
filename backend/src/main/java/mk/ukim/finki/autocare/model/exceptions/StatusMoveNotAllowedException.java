package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.util.Map;

/** Nobody may make this move, for example from Open straight to Completed, or out of Cancelled. */
public class StatusMoveNotAllowedException extends ConflictException {

    public StatusMoveNotAllowedException(WorkOrderStatus from, WorkOrderStatus to) {
        super("STATUS_MOVE_NOT_ALLOWED", "Статусот не може да се смени од „%s“ во „%s“."
                        .formatted(StatusNames.of(from), StatusNames.of(to)),
                Map.of("fromStatus", from, "status", to));
    }
}
