package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Customer;

/**
 * A customer, as the list and the forms show it.
 *
 * @param phone          normalised, for example "+38970123456"
 * @param vehicleCount   how many vehicles the customer owns, deactivated ones included
 * @param workOrderCount how many work orders are or were done for the customer, whatever their status;
 *                       only a customer with no vehicles and no work orders can be deleted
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
        long vehicleCount,
        long workOrderCount
) {

    public static CustomerResponse from(Customer customer, long vehicleCount, long workOrderCount) {
        return new CustomerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getPhone(), customer.getEmail(), customer.getAddress(), customer.getNotes(),
                customer.isActive(), vehicleCount, workOrderCount);
    }
}
