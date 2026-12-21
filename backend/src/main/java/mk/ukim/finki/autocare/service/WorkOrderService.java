package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.NewWalkInDto;
import mk.ukim.finki.autocare.model.dto.WorkOrderCreatedResponse;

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
}
