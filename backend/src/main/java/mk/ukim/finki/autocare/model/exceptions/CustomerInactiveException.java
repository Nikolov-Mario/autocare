package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;

import java.util.Map;

/**
 * An inactive customer can't get a vehicle, by adding or moving one, and can't have a car in the shop. The admin
 * reactivates them first.
 */
public class CustomerInactiveException extends ConflictException {

    /** For the vehicle forms: shown under the owner field. */
    public CustomerInactiveException(Customer customer) {
        this(customer, "ownerId");
    }

    /** @param field the form field the error belongs to, or {@code null} when there is no such field */
    public CustomerInactiveException(Customer customer, String field) {
        super("CUSTOMER_INACTIVE", "Клиентот %s %s е неактивен. Прво активирајте го повторно."
                        .formatted(customer.getFirstName(), customer.getLastName()),
                Map.of("customerId", customer.getId(),
                        "name", customer.getFirstName() + " " + customer.getLastName()),
                field);
    }
}
