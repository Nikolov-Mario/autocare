package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class WorkOrderNotFoundException extends NotFoundException {

    public WorkOrderNotFoundException(Long id) {
        super("WORK_ORDER_NOT_FOUND", "Сервисниот налог не е пронајден.", Map.of("workOrderId", id));
    }
}
