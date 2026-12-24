package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;
import mk.ukim.finki.autocare.model.WorkOrder;
import mk.ukim.finki.autocare.model.enumerations.WorkOrderStatus;

import java.time.LocalDateTime;

/**
 * A booking in the admin's week calendar. It has only what the calendar shows; the rest is on the work order's page.
 *
 * @param status      what has become of it by now; a car that has arrived has the status of its job in the shop
 * @param scheduledAt the booked time by the shop's clock, also when the car came earlier or later
 * @param plate       upper case, as stored, for example "SK 1234 AB"
 * @param make        the make's name, for example "Volkswagen"
 * @param reason      the whole text; the calendar shows its start
 * @param customer    the customer the booking was made for, who may not own the vehicle any more
 * @param mechanic    {@code null} while unassigned
 */
public record BookingResponse(
        Long id,
        WorkOrderStatus status,
        LocalDateTime scheduledAt,
        String plate,
        String make,
        String model,
        String reason,
        CustomerNameResponse customer,
        MechanicResponse mechanic
) {
    public static BookingResponse from(WorkOrder workOrder) {
        Vehicle vehicle = workOrder.getVehicle();
        return new BookingResponse(workOrder.getId(), workOrder.getStatus(), workOrder.getScheduledAt(),
                vehicle.getPlate(), vehicle.getMake().getName(), vehicle.getModel(), workOrder.getReason(),
                CustomerNameResponse.from(workOrder.getCustomer()),
                workOrder.getMechanic() == null ? null : MechanicResponse.from(workOrder.getMechanic()));
    }
}
