package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;

import java.util.Map;

/** A no-show is final, so a booking can't be marked as one before its drop-off time has come. */
public class NoShowTooEarlyException extends ConflictException {

    public NoShowTooEarlyException(WorkOrder booking) {
        super("NO_SHOW_TOO_EARLY",
                ("Терминот е на %s, па „Не се појави“ може да се означи дури тогаш. "
                        + "Ако клиентот откажал, откажете го терминот.")
                        .formatted(BookingTimes.of(booking.getScheduledAt())),
                Map.of("workOrderId", booking.getId(), "scheduledAt", booking.getScheduledAt()));
    }
}
