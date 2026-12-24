package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.time.LocalDateTime;

/**
 * A card on a mechanic's own board. Unlike {@link WorkOrderCardResponse}, it has the customer's name and phone, which
 * a mechanic sees on their own work orders only, and no mechanic, because every card is theirs.
 *
 * @param status      the column the card is in; a booking whose car hasn't come yet is in the upcoming one
 * @param scheduledAt the booked time by the shop's clock, also after the car has come; {@code null} for a walk-in
 * @param plate       upper case, as stored, for example "SK 1234 AB"
 * @param make        the make's name, for example "Volkswagen"
 * @param reason      the whole text; the card shows its start
 * @param customer    the customer the work is done for, who may not own the vehicle any more
 */
public record MyWorkOrderCardResponse(
        Long id,
        WorkOrderStatus status,
        LocalDateTime scheduledAt,
        String plate,
        String make,
        String model,
        String reason,
        WorkOrderCustomerResponse customer
) {
    public static MyWorkOrderCardResponse from(WorkOrder workOrder) {
        Vehicle vehicle = workOrder.getVehicle();
        return new MyWorkOrderCardResponse(workOrder.getId(), workOrder.getStatus(), workOrder.getScheduledAt(),
                vehicle.getPlate(), vehicle.getMake().getName(), vehicle.getModel(), workOrder.getReason(),
                WorkOrderCustomerResponse.from(workOrder.getCustomer()));
    }
}
