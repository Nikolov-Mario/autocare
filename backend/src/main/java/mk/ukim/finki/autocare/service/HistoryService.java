package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.HistoryResponse;
import mk.ukim.finki.autocare.model.dto.VehicleHistoryLookupResponse;
import mk.ukim.finki.autocare.model.dto.VehicleHistoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

/**
 * The service history: the completed work orders. Nothing is copied when a work order is completed, so one that is
 * reopened isn't in the history until it's completed again, and then it's back in its old place.
 */
public interface HistoryService {

    /**
     * The whole shop's history for the admin: every completed work order that passes all the filters. A filter that is
     * {@code null} lets everything through.
     *
     * @param from       the first completion date, by the shop's clock
     * @param to         the last completion date, included
     * @param mechanicId only the work done by this person, who may be deactivated by now
     * @param makeId     only vehicles of this make
     * @param search     words that all have to be found, each in the plate (spaces and dashes ignored), the reason, the
     *                   work done or the name of a part
     * @param pageable   the page and the order: {@code completedAt}, {@code plate}, {@code make}, {@code mechanic} or
     *                   {@code customer}, by default the last completed first
     * @throws mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException when the request asks for another order
     */
    Page<HistoryResponse> findAll(LocalDate from, LocalDate to, Long mechanicId, Long makeId, String search,
                                  Pageable pageable);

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
