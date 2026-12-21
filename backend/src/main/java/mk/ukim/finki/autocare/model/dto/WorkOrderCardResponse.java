package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

/**
 * A card on the admin's board. It has only what the card shows; the rest is on the work order's page.
 *
 * @param status   the column the card is in
 * @param plate    upper case, as stored, for example "SK 1234 AB"
 * @param make     the make's name, for example "Volkswagen"
 * @param reason   the whole text; the card shows its start
 * @param mechanic {@code null} while unassigned
 */
public record WorkOrderCardResponse(
        Long id,
        WorkOrderStatus status,
        String plate,
        String make,
        String model,
        String reason,
        MechanicResponse mechanic
) {
    public static WorkOrderCardResponse from(WorkOrder workOrder) {
        Vehicle vehicle = workOrder.getVehicle();
        return new WorkOrderCardResponse(workOrder.getId(), workOrder.getStatus(), vehicle.getPlate(),
                vehicle.getMake().getName(), vehicle.getModel(), workOrder.getReason(),
                workOrder.getMechanic() == null ? null : MechanicResponse.from(workOrder.getMechanic()));
    }
}
