package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Customer;

/**
 * A vehicle's current owner, as the admin's vehicles list and detail show them. Mechanics never get this.
 *
 * @param phone  normalised, for example "+38970123456"
 * @param active {@code false} marks an inactive customer; their vehicles are still listed
 */
public record VehicleOwnerResponse(
        Long id,
        String firstName,
        String lastName,
        String phone,
        boolean active
) {

    public static VehicleOwnerResponse from(Customer customer) {
        return new VehicleOwnerResponse(customer.getId(), customer.getFirstName(), customer.getLastName(),
                customer.getPhone(), customer.isActive());
    }
}
