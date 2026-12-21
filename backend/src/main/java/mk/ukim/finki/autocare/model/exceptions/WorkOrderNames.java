package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * How an error message names a work order, and how it counts them. Work orders have no number, so it says the day the
 * car came in, the status and the start of the reason: "налог од 21.12.2026, „Отворен“ (Чука напред лево при кочење)".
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

    /**
     * The unfinished work orders that stand in the way of a change, and what to do about them: the newest one is named,
     * the others are only counted. "налог од … (…), и уште 2 налози. Прво завршете ги или откажете ги налозите."
     */
    static String finishFirst(List<WorkOrderStatusChange> newestFirst, ZoneId shopZone) {
        String newest = of(newestFirst.getFirst(), shopZone);
        int others = newestFirst.size() - 1;
        return others == 0
                ? newest + ". Прво завршете го или откажете го налогот."
                : "%s, и уште %s. Прво завршете ги или откажете ги налозите."
                        .formatted(newest, count(others, "налог", "налози"));
    }

    /** "еден сервисен налог", "5 сервисни налози", "21 сервисен налог" */
    static String count(long workOrders) {
        return count(workOrders, "сервисен налог", "сервисни налози");
    }

    /** In Macedonian 21, 31 and so on take the singular, but 11 doesn't. */
    private static String count(long number, String singular, String plural) {
        if (number == 1) {
            return "еден " + singular;
        }
        return number + " " + (number % 10 == 1 && number % 100 != 11 ? singular : plural);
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
