package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Vehicle;

import java.util.Map;

/** A vehicle that has any work order, a cancelled one included, can't be deleted; it can be deactivated instead. */
public class VehicleInUseException extends ConflictException {

    public VehicleInUseException(Vehicle vehicle, long workOrderCount) {
        super("VEHICLE_IN_USE", "Возилото %s не може да се избрише: има %s. Можете да го деактивирате."
                        .formatted(vehicle.getPlate(), WorkOrderNames.count(workOrderCount)),
                Map.of("vehicleId", vehicle.getId(), "plate", vehicle.getPlate(), "workOrderCount", workOrderCount));
    }
}
