package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/**
 * While a car is in the shop, it can't be deactivated and its owner can't be changed. The message names the car's
 * newest unfinished work order and says how many more there are, and {@code details} carries the newest one's id, so
 * the screen can link to it.
 * <p>
 * Another walk-in for the car gets {@link VehicleAlreadyInShopException} instead.
 */
public class VehicleInShopException extends ConflictException {

    private VehicleInShopException(String refusal, Vehicle vehicle, WorkOrder newest,
                                   List<WorkOrderStatusChange> newestFirst, ZoneId shopZone) {
        super("VEHICLE_IN_SHOP", refusal.formatted(vehicle.getPlate()) + ": "
                        + WorkOrderNames.finishFirst(newestFirst, shopZone),
                Map.of("vehicleId", vehicle.getId(), "plate", vehicle.getPlate(),
                        "workOrderId", newest.getId(), "status", newest.getStatus(),
                        "inShopCount", newestFirst.size()));
    }

    /**
     * @param newestFirst when the car came in for each of its unfinished work orders, at least one
     * @param shopZone    the shop's time zone, for the day in the message
     */
    public static VehicleInShopException onDeactivate(Vehicle vehicle, List<WorkOrderStatusChange> newestFirst,
                                                      ZoneId shopZone) {
        return new VehicleInShopException("Возилото %s не може да се деактивира додека е во сервисот",
                vehicle, newestFirst.getFirst().getWorkOrder(), newestFirst, shopZone);
    }

    /**
     * @param newestFirst when the car came in for each of its unfinished work orders, at least one
     * @param shopZone    the shop's time zone, for the day in the message
     */
    public static VehicleInShopException onChangeOwner(Vehicle vehicle, List<WorkOrderStatusChange> newestFirst,
                                                       ZoneId shopZone) {
        return new VehicleInShopException("Сопственикот на %s не може да се смени додека возилото е во сервисот",
                vehicle, newestFirst.getFirst().getWorkOrder(), newestFirst, shopZone);
    }
}
