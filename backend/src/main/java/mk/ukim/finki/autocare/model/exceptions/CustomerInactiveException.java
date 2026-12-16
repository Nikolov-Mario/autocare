package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;

import java.util.Map;

/**
 * A vehicle can only be added for an active customer and only moved to an active one. For an inactive customer,
 * the admin reactivates them first. Shown under the owner field.
 */
public class CustomerInactiveException extends ConflictException {

    public CustomerInactiveException(Customer customer) {
        super("CUSTOMER_INACTIVE", "Клиентот %s %s е неактивен. Прво активирајте го повторно."
                        .formatted(customer.getFirstName(), customer.getLastName()),
                Map.of("customerId", customer.getId(),
                        "name", customer.getFirstName() + " " + customer.getLastName()),
                "ownerId");
    }
}
