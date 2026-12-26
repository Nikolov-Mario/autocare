package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.WorkOrder;

import java.time.Instant;
import java.util.List;

/**
 * One entry in the service history of a vehicle found with the plate lookup, for mechanics and the admin alike. It's
 * {@link VehicleHistoryResponse} without the customer. The notes are the work order's own, which mechanics write and
 * read; the vehicle's notes aren't here.
 *
 * @param id              the work order's id
 * @param completedAt     when the work was first completed; a later correction doesn't change it
 * @param mileageAtIntake {@code null} when not entered
 * @param mechanic        whoever did the work, also when deactivated since; completing a work order needs one
 * @param internalNotes   {@code null} when not entered
 * @param parts           in the order they were entered
 */
public record VehicleHistoryLookupResponse(
        Long id,
        Instant completedAt,
        Integer mileageAtIntake,
        MechanicResponse mechanic,
        String reason,
        String workDone,
        String internalNotes,
        List<PartLineResponse> parts
) {
    public static VehicleHistoryLookupResponse from(WorkOrder workOrder, List<PartLine> parts) {
        return new VehicleHistoryLookupResponse(workOrder.getId(), workOrder.getCompletedAt(),
                workOrder.getMileageAtIntake(), MechanicResponse.from(workOrder.getMechanic()), workOrder.getReason(),
                workOrder.getWorkDone(), workOrder.getInternalNotes(),
                parts.stream().map(PartLineResponse::from).toList());
    }
}
