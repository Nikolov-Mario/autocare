package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Vehicle;

import java.util.Map;

/** An inactive vehicle can't be in the shop. The admin reactivates it first. */
public class VehicleInactiveException extends ConflictException {

    public VehicleInactiveException(Vehicle vehicle) {
        super("VEHICLE_INACTIVE", "Возилото %s е неактивно. Прво активирајте го повторно."
                        .formatted(vehicle.getPlate()),
                Map.of("vehicleId", vehicle.getId(), "plate", vehicle.getPlate()));
    }
}
