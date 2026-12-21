package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;

import java.time.ZoneId;
import java.util.Map;

/**
 * One visit is one work order, so a car that is in the shop can't come in again. The error names the job that is
 * already there, and carries its id so the form can link to it. Shown under the vehicle field.
 */
public class VehicleAlreadyInShopException extends ConflictException {

    /**
     * @param arrival  when the car came in for the unfinished work order it has
     * @param shopZone the shop's time zone, for the day in the message
     */
    public VehicleAlreadyInShopException(WorkOrderStatusChange arrival, ZoneId shopZone) {
        this(arrival.getWorkOrder(), arrival, shopZone);
    }

    private VehicleAlreadyInShopException(WorkOrder existing, WorkOrderStatusChange arrival, ZoneId shopZone) {
        super("VEHICLE_ALREADY_IN_SHOP", "Возилото %s е веќе во сервисот: %s."
                        .formatted(existing.getVehicle().getPlate(), WorkOrderNames.of(arrival, shopZone)),
                Map.of("vehicleId", existing.getVehicle().getId(), "plate", existing.getVehicle().getPlate(),
                        "workOrderId", existing.getId(), "status", existing.getStatus()),
                "vehicleId");
    }
}
