package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.enumerations.FuelType;

/**
 * A vehicle as the plate lookup and the work order's page show it, to mechanics and the admin alike. It has no
 * owner fields at all, and no notes, because the admin writes them and they can mention the owner.
 *
 * @param plate    upper case, as stored, for example "SK 1234 AB"
 * @param make     the make's name, for example "Volkswagen"
 * @param vin      upper case, or {@code null} when not entered
 * @param fuelType {@code null} when not entered
 * @param active   {@code false} marks a deactivated vehicle; those come only when asked for
 */
public record VehicleLookupResponse(
        Long id,
        String plate,
        String make,
        String model,
        int year,
        String vin,
        FuelType fuelType,
        boolean active
) {

    public static VehicleLookupResponse from(Vehicle vehicle) {
        return new VehicleLookupResponse(vehicle.getId(), vehicle.getPlate(), vehicle.getMake().getName(),
                vehicle.getModel(), vehicle.getYear(), vehicle.getVin(), vehicle.getFuelType(), vehicle.isActive());
    }
}
