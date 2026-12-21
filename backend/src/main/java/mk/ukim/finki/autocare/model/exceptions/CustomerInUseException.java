package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;

import java.util.Map;

/**
 * A customer who owns any vehicle, a deactivated one included, or has any work order, a cancelled one included, can't
 * be deleted; they can be deactivated instead.
 */
public class CustomerInUseException extends ConflictException {

    public CustomerInUseException(Customer customer, long vehicleCount, long workOrderCount) {
        super("CUSTOMER_IN_USE", "Клиентот %s %s не може да се избрише: има %s. Можете да го деактивирате."
                        .formatted(customer.getFirstName(), customer.getLastName(),
                                usedBy(vehicleCount, workOrderCount)),
                Map.of("customerId", customer.getId(), "vehicleCount", vehicleCount,
                        "workOrderCount", workOrderCount));
    }

    /** "4 возила", "5 сервисни налози" or "4 возила и 5 сервисни налози" */
    private static String usedBy(long vehicleCount, long workOrderCount) {
        if (workOrderCount == 0) {
            return vehicles(vehicleCount);
        }
        String workOrders = WorkOrderNames.count(workOrderCount);
        return vehicleCount == 0 ? workOrders : vehicles(vehicleCount) + " и " + workOrders;
    }

    private static String vehicles(long vehicleCount) {
        return vehicleCount == 1 ? "едно возило" : vehicleCount + " возила";
    }
}
