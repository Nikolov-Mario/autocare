package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;

import java.time.Instant;

/**
 * A row in the admin's list of every completed work order. It has only what the row shows; the mileage, the parts and
 * the notes are on the work order's page.
 *
 * @param id          the work order's id
 * @param completedAt when the work was first completed; a later correction doesn't change it
 * @param plate       upper case, as stored, for example "SK 1234 AB"
 * @param make        the make's name, for example "Volkswagen"
 * @param customer    the customer the work was done for, who may not own the vehicle any more
 * @param mechanic    whoever did the work, also when deactivated since; completing a work order needs one
 */
public record HistoryResponse(
        Long id,
        Instant completedAt,
        String plate,
        String make,
        String model,
        CustomerNameResponse customer,
        MechanicResponse mechanic,
        String reason,
        String workDone
) {
    public static HistoryResponse from(WorkOrder workOrder) {
        Vehicle vehicle = workOrder.getVehicle();
        return new HistoryResponse(workOrder.getId(), workOrder.getCompletedAt(), vehicle.getPlate(),
                vehicle.getMake().getName(), vehicle.getModel(), CustomerNameResponse.from(workOrder.getCustomer()),
                MechanicResponse.from(workOrder.getMechanic()), workOrder.getReason(), workOrder.getWorkDone());
    }
}
