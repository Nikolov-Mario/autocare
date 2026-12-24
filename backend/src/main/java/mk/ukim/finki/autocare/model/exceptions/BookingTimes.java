package mk.ukim.finki.autocare.model.exceptions;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** How an error message writes the time of a booking: "28.12.2026 во 09:00". */
final class BookingTimes {

    private static final DateTimeFormatter DAY_AND_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy 'во' HH:mm");

    private BookingTimes() {
    }

    static String of(LocalDateTime scheduledAt) {
        return DAY_AND_TIME.format(scheduledAt);
    }
}
