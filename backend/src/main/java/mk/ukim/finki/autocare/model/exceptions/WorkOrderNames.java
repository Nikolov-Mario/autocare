package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * How an error message names a work order. Work orders have no number, so it says the day the car came in, the
 * status and the start of the reason: "налог од 21.12.2026, „Отворен“ (Чука напред лево при кочење)".
 */
final class WorkOrderNames {

    /** A longer reason is cut here and gets "…". */
    private static final int REASON_LENGTH = 60;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private WorkOrderNames() {
    }

    static String of(WorkOrder workOrder, ZoneId shopZone) {
        return "налог од %s, „%s“ (%s)".formatted(DAY.format(workOrder.getCreatedAt().atZone(shopZone)),
                StatusNames.of(workOrder.getStatus()), startOf(workOrder.getReason()));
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
