package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Customer;

/**
 * The customer a work order is for, as its page shows them: the name and the phone, and nothing else, because the
 * assigned mechanic gets this too.
 *
 * @param phone normalised, for example "+38970123456"
 */
public record WorkOrderCustomerResponse(
        String firstName,
        String lastName,
        String phone
) {
    public static WorkOrderCustomerResponse from(Customer customer) {
        return new WorkOrderCustomerResponse(customer.getFirstName(), customer.getLastName(), customer.getPhone());
    }
}
