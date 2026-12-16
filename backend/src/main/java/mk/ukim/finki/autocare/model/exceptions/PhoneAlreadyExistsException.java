package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;

import java.util.Map;

/**
 * No two customers share a phone, deactivated ones included. The message names the customer who has it,
 * and {@code details} carries their id and whether they are inactive, so the form can link to them
 * or offer to reactivate them instead of creating a duplicate.
 */
public class PhoneAlreadyExistsException extends ConflictException {

    public PhoneAlreadyExistsException(Customer existing) {
        super("PHONE_ALREADY_EXISTS", message(existing),
                Map.of("customerId", existing.getId(), "inactive", !existing.isActive(), "name", fullName(existing)),
                "phone");
    }

    private static String message(Customer existing) {
        return existing.isActive()
                ? "Клиентот %s веќе го има овој телефонски број.".formatted(fullName(existing))
                : "Неактивниот клиент %s веќе го има овој телефонски број. Можете повторно да го активирате."
                        .formatted(fullName(existing));
    }

    private static String fullName(Customer customer) {
        return customer.getFirstName() + " " + customer.getLastName();
    }
}
