package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.MechanicChangeDto;
import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDetailResponse;
import mk.ukim.finki.autocare.model.dto.WorkOrderDto;

/** The shop's work orders. Their status is changed only through {@link WorkOrderStatusService}. */
public interface WorkOrderService {

    /**
     * Opens a work order for a car that came in without a booking. It starts as open, for the vehicle's current
     * owner, and its status log gets the first line. Refused when the vehicle or its owner is inactive, when the
     * car is already in the shop, and when the chosen mechanic is deactivated.
     *
     * @param userId the logged-in user who adds it
     */
    WorkOrderCreatedResponse addWalkIn(Long userId, NewWalkInDto dto);

    /**
     * Everything the work order's page shows, whatever its status. The admin may open any work order, a mechanic only
     * the ones assigned to them.
     *
     * @param userId the logged-in user who opens it
     */
    WorkOrderDetailResponse findById(Long id, Long userId);

    /**
     * Saves the work done, parts, mileage and notes, as the admin or the assigned mechanic. Refused when the work
     * order isn't an unfinished one in the shop, and when someone has changed any of these since the form was loaded.
     * A refused save changes nothing.
     *
     * @param userId the logged-in user who saves it
     */
    WorkOrderDetailResponse edit(Long id, Long userId, WorkOrderDto dto);

    /**
     * Gives an unfinished work order in the shop to an active mechanic or the admin, or to nobody. The status stays.
     */
    WorkOrderDetailResponse assign(Long id, MechanicChangeDto dto);
}
