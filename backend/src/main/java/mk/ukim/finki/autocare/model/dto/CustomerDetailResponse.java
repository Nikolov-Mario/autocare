package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Customer;

import java.util.List;

/**
 * A customer's detail: their fields and all the vehicles they own.
 *
 * @param phone          normalised, for example "+38970123456"
 * @param workOrderCount how many work orders are or were done for the customer, whatever their status;
 *                       only a customer with no vehicles and no work orders can be deleted
 * @param vehicles       every vehicle the customer owns, deactivated ones included, sorted by plate
 */
public record CustomerDetailResponse(
        Long id,
        String firstName,
        String lastName,
        String phone,
        String email,
        String address,
        String notes,
        boolean active,
        long workOrderCount,
        List<CustomerVehicleResponse> vehicles
) {

    public static CustomerDetailResponse from(Customer customer, long workOrderCount,
                                              List<CustomerVehicleResponse> vehicles) {
        return new CustomerDetailResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getPhone(), customer.getEmail(), customer.getAddress(), customer.getNotes(),
                customer.isActive(), workOrderCount, vehicles);
    }
}
