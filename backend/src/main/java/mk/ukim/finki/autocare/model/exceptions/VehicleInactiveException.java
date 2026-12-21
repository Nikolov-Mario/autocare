package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Vehicle;

import java.util.Map;

/** An inactive vehicle can't be in the shop. The admin reactivates it first. */
public class VehicleInactiveException extends ConflictException {

    public VehicleInactiveException(Vehicle vehicle) {
        this(vehicle, null);
    }

    /** @param field the form field the error belongs to, or {@code null} when there is no such field */
    public VehicleInactiveException(Vehicle vehicle, String field) {
        super("VEHICLE_INACTIVE", "Возилото %s е неактивно. Прво активирајте го повторно."
                        .formatted(vehicle.getPlate()),
                Map.of("vehicleId", vehicle.getId(), "plate", vehicle.getPlate()), field);
    }
}
