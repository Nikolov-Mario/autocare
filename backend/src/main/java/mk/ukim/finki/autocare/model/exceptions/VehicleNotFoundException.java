package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class VehicleNotFoundException extends NotFoundException {

    public VehicleNotFoundException(Long id) {
        super("VEHICLE_NOT_FOUND", "Возилото не е пронајдено.", Map.of("vehicleId", id));
    }
}
