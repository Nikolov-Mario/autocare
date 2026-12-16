package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;

import java.util.Map;

/**
 * A customer who owns any vehicle, a deactivated one included, can't be deleted; they can be deactivated instead.
 * Bookings and work orders will count as use too, once they exist.
 */
public class CustomerInUseException extends ConflictException {

    public CustomerInUseException(Customer customer, long vehicleCount) {
        super("CUSTOMER_IN_USE", "Клиентот %s %s не може да се избрише: %s. Можете да го деактивирате."
                        .formatted(customer.getFirstName(), customer.getLastName(), owns(vehicleCount)),
                Map.of("customerId", customer.getId(), "vehicleCount", vehicleCount));
    }

    /** "има едно возило", "има 4 возила" */
    private static String owns(long vehicleCount) {
        return vehicleCount == 1 ? "има едно возило" : "има %d возила".formatted(vehicleCount);
    }
}
