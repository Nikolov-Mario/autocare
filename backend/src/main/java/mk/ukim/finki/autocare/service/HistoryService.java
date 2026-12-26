package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.VehicleHistoryLookupResponse;
import mk.ukim.finki.autocare.model.dto.VehicleHistoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * The service history: the completed work orders. Nothing is copied when a work order is completed, so one that is
 * reopened isn't in the history until it's completed again, and then it's back in its old place.
 */
public interface HistoryService {

    /**
     * A vehicle's history for the admin, with the customer each visit was done for. A deactivated vehicle has one too.
     *
     * @param pageable the page; always the last completed first
     * @throws mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException when the request asks for any order
     */
    Page<VehicleHistoryResponse> findByVehicle(Long vehicleId, Pageable pageable);

    /**
     * The same history without the customers, for mechanics and the admin alike. A mechanic may see any vehicle's,
     * whoever did the work.
     *
     * @param pageable the page; always the last completed first
     * @throws mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException when the request asks for any order
     */
    Page<VehicleHistoryLookupResponse> lookupByVehicle(Long vehicleId, Pageable pageable);
}
