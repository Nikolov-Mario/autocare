package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.util.Arrays;
import java.util.Optional;

import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.BOOKED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.CANCELLED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.COMPLETED;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.IN_PROGRESS;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.NO_SHOW;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.OPEN;
import static mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus.WAITING_FOR_PARTS;

/**
 * Every status move a work order can make, as a booking and while the car is in the shop, and who may make it.
 * A move that isn't here isn't allowed for anyone.
 */
enum StatusMove {

    ARRIVE(BOOKED, OPEN, Who.ADMIN),
    CANCEL_BOOKING(BOOKED, CANCELLED, Who.ADMIN),
    MARK_NO_SHOW(BOOKED, NO_SHOW, Who.ADMIN),

    START(OPEN, IN_PROGRESS, Who.ADMIN_OR_ASSIGNED_MECHANIC),
    WAIT_FOR_PARTS(IN_PROGRESS, WAITING_FOR_PARTS, Who.ADMIN_OR_ASSIGNED_MECHANIC),
    PARTS_ARRIVED(WAITING_FOR_PARTS, IN_PROGRESS, Who.ADMIN_OR_ASSIGNED_MECHANIC),
    COMPLETE(IN_PROGRESS, COMPLETED, Who.ADMIN_OR_ASSIGNED_MECHANIC),

    CANCEL_OPEN(OPEN, CANCELLED, Who.ADMIN),
    CANCEL_IN_PROGRESS(IN_PROGRESS, CANCELLED, Who.ADMIN),
    CANCEL_WAITING(WAITING_FOR_PARTS, CANCELLED, Who.ADMIN),
    REOPEN(COMPLETED, IN_PROGRESS, Who.ADMIN);

    private enum Who { ADMIN, ADMIN_OR_ASSIGNED_MECHANIC }

    private final WorkOrderStatus from;
    private final WorkOrderStatus to;
    private final Who who;

    StatusMove(WorkOrderStatus from, WorkOrderStatus to, Who who) {
        this.from = from;
        this.to = to;
        this.who = who;
    }

    /** The move between these two statuses, or empty when there is none. */
    static Optional<StatusMove> between(WorkOrderStatus from, WorkOrderStatus to) {
        return Arrays.stream(values()).filter(move -> move.from == from && move.to == to).findFirst();
    }

    boolean isAdminOnly() {
        return this.who == Who.ADMIN;
    }
}
