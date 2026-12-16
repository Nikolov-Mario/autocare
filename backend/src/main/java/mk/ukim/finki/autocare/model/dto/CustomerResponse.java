package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Customer;

/**
 * A customer, as the list and the forms show it.
 *
 * @param phone        normalised, for example "+38970123456"
 * @param vehicleCount how many vehicles the customer owns, deactivated ones included;
 *                     only a customer with none can be deleted
 */
public record CustomerResponse(
        Long id,
        String firstName,
        String lastName,
        String phone,
        String email,
        String address,
        String notes,
        boolean active,
        long vehicleCount
) {

    public static CustomerResponse from(Customer customer, long vehicleCount) {
        return new CustomerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getPhone(), customer.getEmail(), customer.getAddress(), customer.getNotes(),
                customer.isActive(), vehicleCount);
    }
}
