package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;

import java.util.Map;

/**
 * The form was out of date: someone has changed the work done, parts, mileage or notes since it was loaded. Nothing
 * is saved, so their changes aren't overwritten.
 */
public class WorkOrderEditedException extends ConflictException {

    public WorkOrderEditedException(WorkOrder workOrder) {
        super("WORK_ORDER_EDITED",
                "Некој во меѓувреме ги смени податоците на овој налог. Вчитајте го повторно пред да зачувате.",
                Map.of("workOrderId", workOrder.getId()));
    }
}
