package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;

import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

/**
 * What stands in the way when a vehicle or a customer is deactivated, or when a car changes owner: the unfinished work
 * orders in the shop and the open bookings. The error message lists every one of them and says what to do.
 *
 * @param inShop   when the car came in for each unfinished work order in the shop, the last arrival first
 * @param bookings the open bookings, the earliest first
 * @param shopZone the shop's time zone, for the days in the message
 */
public record UnfinishedWork(List<WorkOrderStatusChange> inShop, List<WorkOrder> bookings, ZoneId shopZone) {

    public boolean isEmpty() {
        return this.inShop.isEmpty() && this.bookings.isEmpty();
    }

    /** The one the message starts with: a work order in the shop, or an open booking if there is none. */
    WorkOrder first() {
        return this.inShop.isEmpty() ? this.bookings.getFirst() : this.inShop.getFirst().getWorkOrder();
    }

    /**
     * The rest of a message that ends in "додека": "е во сервисот: налог од 24.12.2026, „Во тек“ (…). Прво завршете го
     * или откажете го налогот. Има и закажан термин: 15.01.2027 во 10:00 (…). Прво откажете го терминот или, …".
     *
     * @param inShopText how the message says that something is in the shop, for example "е во сервисот"
     * @param withPlates {@code true}: each one starts with its car's plate, for a customer, who can have several cars
     */
    String describe(String inShopText, boolean withPlates) {
        if (this.bookings.isEmpty()) {
            return inShopText + ": " + describeInShop(withPlates);
        }
        if (this.inShop.isEmpty()) {
            return "има " + describeBookings(withPlates);
        }
        return inShopText + ": " + describeInShop(withPlates) + " Има и " + describeBookings(withPlates);
    }

    private String describeInShop(boolean withPlates) {
        String workOrders = this.inShop.stream()
                .map(arrival -> plate(arrival.getWorkOrder(), withPlates) + WorkOrderNames.of(arrival, this.shopZone))
                .collect(Collectors.joining("; "));
        return workOrders + (this.inShop.size() == 1
                ? ". Прво завршете го или откажете го налогот."
                : ". Прво завршете ги или откажете ги налозите.");
    }

    /** Only a booking whose time has passed can be a no-show; any other can only be cancelled. */
    private String describeBookings(boolean withPlates) {
        String times = this.bookings.stream()
                .map(booking -> plate(booking, withPlates) + WorkOrderNames.ofBooking(booking))
                .collect(Collectors.joining("; "));
        return this.bookings.size() == 1
                ? "закажан термин: " + times
                        + ". Прво откажете го терминот или, ако поминал, означете „Не се појави“."
                : "закажани термини: " + times
                        + ". Прво откажете ги термините или, ако поминале, означете „Не се појави“.";
    }

    private static String plate(WorkOrder workOrder, boolean withPlates) {
        return withPlates ? workOrder.getVehicle().getPlate() + ", " : "";
    }
}
