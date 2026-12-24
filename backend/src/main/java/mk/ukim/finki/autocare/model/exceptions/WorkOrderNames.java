package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * How an error message names a work order, and how it counts them. Work orders have no number, so it says the day the
 * car came in, the status and the start of the reason: "налог од 21.12.2026, „Отворен“ (Чука напред лево при кочење)".
 * An open booking, whose car hasn't come yet, goes by its time instead: "28.12.2026 во 09:00 (Чука напред лево)".
 * <p>
 * The day comes from the work order's arrival, its status log line to {@code OPEN}. The record itself can be older: a
 * booking is made before the car comes.
 */
final class WorkOrderNames {

    /** A longer reason is cut here and gets "…". */
    private static final int REASON_LENGTH = 60;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private WorkOrderNames() {
    }

    static String of(WorkOrderStatusChange arrival, ZoneId shopZone) {
        WorkOrder workOrder = arrival.getWorkOrder();
        return "налог од %s, „%s“ (%s)".formatted(DAY.format(arrival.getChangedAt().atZone(shopZone)),
                StatusNames.of(workOrder.getStatus()), startOf(workOrder.getReason()));
    }

    static String ofBooking(WorkOrder booking) {
        return "%s (%s)".formatted(BookingTimes.of(booking.getScheduledAt()), startOf(booking.getReason()));
    }

    /**
     * "еден сервисен налог", "5 сервисни налози", "21 сервисен налог". In Macedonian 21, 31 and so on take the
     * singular, but 11 doesn't.
     */
    static String count(long workOrders) {
        if (workOrders == 1) {
            return "еден сервисен налог";
        }
        return workOrders + (workOrders % 10 == 1 && workOrders % 100 != 11 ? " сервисен налог" : " сервисни налози");
    }

    /** On one line. Counted in whole characters, so an emoji is never cut in half. */
    private static String startOf(String reason) {
        String line = reason.strip().replaceAll("\\s+", " ");
        if (line.codePointCount(0, line.length()) <= REASON_LENGTH) {
            return line;
        }
        return line.substring(0, line.offsetByCodePoints(0, REASON_LENGTH)).strip() + "…";
    }
}
