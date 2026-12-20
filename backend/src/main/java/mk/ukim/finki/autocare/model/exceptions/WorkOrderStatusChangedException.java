package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;

import java.util.Map;

/**
 * The user's screen was out of date: someone has changed the status since. Nothing is changed, and the error says
 * what the status is now.
 */
public class WorkOrderStatusChangedException extends ConflictException {

    public WorkOrderStatusChangedException(WorkOrder workOrder) {
        super("WORK_ORDER_STATUS_CHANGED",
                "Некој во меѓувреме го смени статусот на овој налог: сега е „%s“. Освежете ја страницата."
                        .formatted(StatusNames.of(workOrder.getStatus())),
                Map.of("workOrderId", workOrder.getId(), "status", workOrder.getStatus()));
    }
}
