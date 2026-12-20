package mk.ukim.finki.autocare.model.exceptions;

/**
 * A mechanic works only on the work orders assigned to them. An unassigned one and a colleague's get the same
 * answer, because mechanics don't see either of them.
 */
public class WorkOrderNotAssignedToYouException extends ForbiddenException {

    public WorkOrderNotAssignedToYouException() {
        super("WORK_ORDER_NOT_ASSIGNED_TO_YOU", "Овој сервисен налог не ви е доделен вам.");
    }
}
