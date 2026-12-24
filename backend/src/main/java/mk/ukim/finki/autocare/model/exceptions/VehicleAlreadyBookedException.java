package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;

import java.util.Map;

/**
 * The same car can't have two open bookings at the same time. The error carries the id of the booking that is already
 * there, so the form can link to it. Shown under the time field.
 */
public class VehicleAlreadyBookedException extends ConflictException {

    /** @param existing the car's open booking at that time */
    public VehicleAlreadyBookedException(WorkOrder existing) {
        super("VEHICLE_ALREADY_BOOKED", "Возилото %s веќе има термин на %s (%s)."
                        .formatted(existing.getVehicle().getPlate(), BookingTimes.of(existing.getScheduledAt()),
                                WorkOrderNames.startOf(existing.getReason())),
                Map.of("vehicleId", existing.getVehicle().getId(), "plate", existing.getVehicle().getPlate(),
                        "workOrderId", existing.getId(), "scheduledAt", existing.getScheduledAt()),
                "scheduledAt");
    }
}
