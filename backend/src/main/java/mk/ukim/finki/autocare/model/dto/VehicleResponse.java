package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.enumerations.FuelType;

/**
 * A vehicle with its owner, as the admin's vehicles list, detail and forms show it.
 * It carries owner fields, so it is never sent to a mechanic.
 *
 * @param plate          upper case, as stored, for example "SK 1234 AB"
 * @param make           the make's name, for example "Volkswagen"
 * @param vin            upper case, or {@code null} when not entered
 * @param fuelType       {@code null} when not entered
 * @param owner          the current owner
 * @param workOrderCount how many work orders the vehicle has, whatever their status;
 *                       only a vehicle with none can be deleted
 */
public record VehicleResponse(
        Long id,
        String plate,
        Long makeId,
        String make,
        String model,
        int year,
        String vin,
        FuelType fuelType,
        String notes,
        boolean active,
        VehicleOwnerResponse owner,
        long workOrderCount
) {

    public static VehicleResponse from(Vehicle vehicle, long workOrderCount) {
        return new VehicleResponse(vehicle.getId(), vehicle.getPlate(), vehicle.getMake().getId(),
                vehicle.getMake().getName(), vehicle.getModel(), vehicle.getYear(), vehicle.getVin(),
                vehicle.getFuelType(), vehicle.getNotes(), vehicle.isActive(),
                VehicleOwnerResponse.from(vehicle.getOwner()), workOrderCount);
    }
}
