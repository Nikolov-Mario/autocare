package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;

import java.util.Map;

/** The time and reason of a booking can be changed only until the car comes, or until the booking ends without it. */
public class BookingReadOnlyException extends ConflictException {

    public BookingReadOnlyException(WorkOrder workOrder) {
        super("BOOKING_READ_ONLY", "Терминот веќе не може да се менува: статусот сега е „%s“."
                        .formatted(StatusNames.of(workOrder.getStatus())),
                Map.of("workOrderId", workOrder.getId(), "status", workOrder.getStatus()));
    }
}
