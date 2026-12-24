package mk.ukim.finki.autocare.model.enumerations;

import java.util.Set;

/**
 * Where a work order stands. It starts as a booking ({@link #BOOKED}) or, for a walk-in, directly in the shop
 * ({@link #OPEN}).
 */
public enum WorkOrderStatus {

    /** The appointment is made and the car hasn't come yet. */
    BOOKED,

    /** The car is in the shop and nobody has started on it. */
    OPEN,

    IN_PROGRESS,

    WAITING_FOR_PARTS,

    /** The work is done and the car's service history has it. Only the admin can reopen it. */
    COMPLETED,

    /** Final: the booking was called off, or the car left without the work. */
    CANCELLED,

    /** Final: the car never came. */
    NO_SHOW;

    /** The car is in the shop and its job isn't finished. */
    public static final Set<WorkOrderStatus> IN_SHOP = Set.of(OPEN, IN_PROGRESS, WAITING_FOR_PARTS);

    /** There is still work to do: an open booking, or a job in the shop that isn't finished. */
    public static final Set<WorkOrderStatus> UNFINISHED = Set.of(BOOKED, OPEN, IN_PROGRESS, WAITING_FOR_PARTS);
}
