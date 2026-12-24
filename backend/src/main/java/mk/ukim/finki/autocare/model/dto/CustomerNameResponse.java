package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Customer;

/** A customer by name only, for a place that doesn't show their phone, such as the week calendar. */
public record CustomerNameResponse(
        String firstName,
        String lastName
) {
    public static CustomerNameResponse from(Customer customer) {
        return new CustomerNameResponse(customer.getFirstName(), customer.getLastName());
    }
}
