package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

/**
 * A card on a mechanic's own board. Unlike {@link WorkOrderCardResponse}, it has the customer's name and phone, which
 * a mechanic sees on their own work orders only, and no mechanic, because every card is theirs.
 *
 * @param status   the column the card is in
 * @param plate    upper case, as stored, for example "SK 1234 AB"
 * @param make     the make's name, for example "Volkswagen"
 * @param reason   the whole text; the card shows its start
 * @param customer the customer the work is done for, who may not own the vehicle any more
 */
public record MyWorkOrderCardResponse(
        Long id,
        WorkOrderStatus status,
        String plate,
        String make,
        String model,
        String reason,
        WorkOrderCustomerResponse customer
) {
    public static MyWorkOrderCardResponse from(WorkOrder workOrder) {
        Vehicle vehicle = workOrder.getVehicle();
        return new MyWorkOrderCardResponse(workOrder.getId(), workOrder.getStatus(), vehicle.getPlate(),
                vehicle.getMake().getName(), vehicle.getModel(), workOrder.getReason(),
                WorkOrderCustomerResponse.from(workOrder.getCustomer()));
    }
}
