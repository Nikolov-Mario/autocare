package mk.ukim.finki.autocare.model.exceptions;

import java.time.LocalDateTime;
import java.util.Map;

/** A car can't be booked for a time that has already passed. Shown under the time field. */
public class BookingTimePassedException extends BadRequestException {

    public BookingTimePassedException(LocalDateTime scheduledAt) {
        super("BOOKING_TIME_PASSED", "Терминот %s веќе помина. Изберете друго време."
                        .formatted(BookingTimes.of(scheduledAt)),
                Map.of("scheduledAt", scheduledAt), "scheduledAt");
    }
}
