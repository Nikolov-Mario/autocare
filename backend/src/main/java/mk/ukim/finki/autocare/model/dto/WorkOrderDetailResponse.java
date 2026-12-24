package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.PartLine;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.WorkOrderStatusChange;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything the work order's page shows, the same for the admin and the assigned mechanic. So it has the customer's
 * name and phone but nothing else about them, and not the vehicle's notes, which only the admin sees.
 *
 * @param vehicle             the same fields as in the plate lookup
 * @param customer            the customer the work is done for, who may not own the vehicle any more
 * @param mechanic            {@code null} while unassigned
 * @param scheduledAt         when a booked car is dropped off, by the shop's clock; {@code null} for a walk-in. It
 *                            stays after the car has come.
 * @param completedAt         when the work was first completed, or {@code null} if it never was
 * @param lastRecordedMileage the mileage of the vehicle's most recent earlier visit that has one, or {@code null}.
 *                            The page warns when a lower one is entered.
 * @param parts               in the order they were entered
 * @param statusLog           oldest first
 * @param editVersion         sent back when the form is saved, see {@link WorkOrderDto}
 */
public record WorkOrderDetailResponse(
        Long id,
        WorkOrderStatus status,
        VehicleLookupResponse vehicle,
        WorkOrderCustomerResponse customer,
        MechanicResponse mechanic,
        LocalDateTime scheduledAt,
        String reason,
        Integer mileageAtIntake,
        Integer lastRecordedMileage,
        String workDone,
        String internalNotes,
        List<PartLineResponse> parts,
        Instant completedAt,
        List<WorkOrderStatusChangeResponse> statusLog,
        int editVersion
) {
    public static WorkOrderDetailResponse from(WorkOrder workOrder, List<PartLine> parts,
                                               List<WorkOrderStatusChange> statusLog, Integer lastRecordedMileage) {
        return new WorkOrderDetailResponse(workOrder.getId(), workOrder.getStatus(),
                VehicleLookupResponse.from(workOrder.getVehicle()),
                WorkOrderCustomerResponse.from(workOrder.getCustomer()),
                workOrder.getMechanic() == null ? null : MechanicResponse.from(workOrder.getMechanic()),
                workOrder.getScheduledAt(), workOrder.getReason(), workOrder.getMileageAtIntake(), lastRecordedMileage,
                workOrder.getWorkDone(), workOrder.getInternalNotes(),
                parts.stream().map(PartLineResponse::from).toList(),
                workOrder.getCompletedAt(),
                statusLog.stream().map(WorkOrderStatusChangeResponse::from).toList(),
                workOrder.getEditVersion());
    }
}
