package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.Vehicle;

import java.util.Map;

/**
 * A customer can't be deactivated while a car is in the shop for them or they have an open booking. The message lists
 * their unfinished work orders and open bookings, each with the car's plate, and {@code details} carries the id of the
 * first one, so the screen can link to it.
 */
public class CustomerHasUnfinishedWorkException extends ConflictException {

    /** @param unfinished the work orders and bookings made for the customer, at least one */
    public CustomerHasUnfinishedWorkException(Customer customer, UnfinishedWork unfinished) {
        this(customer, unfinished, unfinished.first().getVehicle());
    }

    private CustomerHasUnfinishedWorkException(Customer customer, UnfinishedWork unfinished, Vehicle firstVehicle) {
        super(unfinished.inShop().isEmpty() ? "CUSTOMER_VEHICLE_BOOKED" : "CUSTOMER_VEHICLE_IN_SHOP",
                "Клиентот %s %s не може да се деактивира додека %s".formatted(customer.getFirstName(),
                        customer.getLastName(), unfinished.describe("има возило во сервисот", true)),
                Map.of("customerId", customer.getId(), "name", customer.getFirstName() + " " + customer.getLastName(),
                        "vehicleId", firstVehicle.getId(), "plate", firstVehicle.getPlate(),
                        "workOrderId", unfinished.first().getId(), "status", unfinished.first().getStatus(),
                        "inShopCount", unfinished.inShop().size(), "bookingCount", unfinished.bookings().size()));
    }
}
