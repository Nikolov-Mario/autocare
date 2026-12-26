package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.WorkOrder;

import java.time.Instant;
import java.util.List;

/**
 * One entry in a vehicle's service history, a completed visit, as the admin sees it. It names the customer, so it is
 * never sent to a mechanic; {@link VehicleHistoryLookupResponse} is their version.
 *
 * @param id              the work order's id
 * @param completedAt     when the work was first completed; a later correction doesn't change it
 * @param mileageAtIntake {@code null} when not entered
 * @param mechanic        whoever did the work, also when deactivated since; completing a work order needs one
 * @param internalNotes   {@code null} when not entered
 * @param parts           in the order they were entered
 * @param customer        the customer the work was done for, who may not own the vehicle any more
 */
public record VehicleHistoryResponse(
        Long id,
        Instant completedAt,
        Integer mileageAtIntake,
        MechanicResponse mechanic,
        String reason,
        String workDone,
        String internalNotes,
        List<PartLineResponse> parts,
        CustomerNameResponse customer
) {
    public static VehicleHistoryResponse from(WorkOrder workOrder, List<PartLine> parts) {
        return new VehicleHistoryResponse(workOrder.getId(), workOrder.getCompletedAt(),
                workOrder.getMileageAtIntake(), MechanicResponse.from(workOrder.getMechanic()), workOrder.getReason(),
                workOrder.getWorkDone(), workOrder.getInternalNotes(),
                parts.stream().map(PartLineResponse::from).toList(),
                CustomerNameResponse.from(workOrder.getCustomer()));
    }
}
