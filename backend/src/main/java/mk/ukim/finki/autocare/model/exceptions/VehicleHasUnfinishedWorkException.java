package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Vehicle;

import java.util.Map;

/**
 * While a car is in the shop or has an open booking, it can't be deactivated and its owner can't be changed. The
 * message lists the car's unfinished work orders and open bookings, and {@code details} carries the id of the first
 * one, so the screen can link to it.
 * <p>
 * Another walk-in for a car in the shop gets {@link VehicleAlreadyInShopException} instead.
 */
public class VehicleHasUnfinishedWorkException extends ConflictException {

    private VehicleHasUnfinishedWorkException(String refusal, Vehicle vehicle, UnfinishedWork unfinished) {
        super(unfinished.inShop().isEmpty() ? "VEHICLE_BOOKED" : "VEHICLE_IN_SHOP",
                refusal.formatted(vehicle.getPlate()) + " " + unfinished.describe("е во сервисот", false),
                Map.of("vehicleId", vehicle.getId(), "plate", vehicle.getPlate(),
                        "workOrderId", unfinished.first().getId(), "status", unfinished.first().getStatus(),
                        "inShopCount", unfinished.inShop().size(), "bookingCount", unfinished.bookings().size()));
    }

    /** @param unfinished what the car is in the shop or booked for, at least one */
    public static VehicleHasUnfinishedWorkException onDeactivate(Vehicle vehicle, UnfinishedWork unfinished) {
        return new VehicleHasUnfinishedWorkException("Возилото %s не може да се деактивира додека", vehicle,
                unfinished);
    }

    /** @param unfinished what the car is in the shop or booked for, at least one */
    public static VehicleHasUnfinishedWorkException onChangeOwner(Vehicle vehicle, UnfinishedWork unfinished) {
        return new VehicleHasUnfinishedWorkException("Сопственикот на %s не може да се смени додека возилото", vehicle,
                unfinished);
    }
}
