package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;

/**
 * One vehicle in a customer's detail.
 *
 * @param plate upper case, as entered, for example "SK 1234 AB"
 * @param make  the make's name, for example "Volkswagen"
 */
public record CustomerVehicleResponse(
        Long id,
        String plate,
        String make,
        String model,
        int year,
        boolean active
) {

    public static CustomerVehicleResponse from(Vehicle vehicle) {
        return new CustomerVehicleResponse(vehicle.getId(), vehicle.getPlate(), vehicle.getMake().getName(),
                vehicle.getModel(), vehicle.getYear(), vehicle.isActive());
    }
}
