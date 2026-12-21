package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Customer;
import mk.ukim.finki.autocare.model.WorkOrder;

import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/**
 * A customer can't be deactivated while a car is in the shop for them. The message names their newest unfinished work
 * order, with the car's plate, and says how many more there are; {@code details} carries the newest one's id, so the
 * screen can link to it.
 */
public class CustomerVehicleInShopException extends ConflictException {

    /**
     * @param newestFirst the unfinished work orders done for the customer, at least one
     * @param shopZone    the shop's time zone, for the day in the message
     */
    public CustomerVehicleInShopException(Customer customer, List<WorkOrder> newestFirst, ZoneId shopZone) {
        this(customer, newestFirst.getFirst(), newestFirst, shopZone);
    }

    private CustomerVehicleInShopException(Customer customer, WorkOrder newest, List<WorkOrder> newestFirst,
                                           ZoneId shopZone) {
        super("CUSTOMER_VEHICLE_IN_SHOP",
                "Клиентот %s %s не може да се деактивира додека има возило во сервисот: %s, %s"
                        .formatted(customer.getFirstName(), customer.getLastName(), newest.getVehicle().getPlate(),
                                WorkOrderNames.finishFirst(newestFirst, shopZone)),
                Map.of("customerId", customer.getId(), "name", customer.getFirstName() + " " + customer.getLastName(),
                        "vehicleId", newest.getVehicle().getId(), "plate", newest.getVehicle().getPlate(),
                        "workOrderId", newest.getId(), "status", newest.getStatus(),
                        "inShopCount", newestFirst.size()));
    }
}
