package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.NewVehicleDto;
import mk.ukim.finki.autocare.model.dto.OwnerChangeDto;
import mk.ukim.finki.autocare.model.dto.VehicleChoiceResponse;
import mk.ukim.finki.autocare.model.dto.VehicleDto;
import mk.ukim.finki.autocare.model.dto.VehicleLookupResponse;
import mk.ukim.finki.autocare.model.dto.VehicleResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * The shop's vehicles, as the admin keeps them. The plate is stored in upper case ("SK 1234-AB") and compared
 * without spaces and dashes; no two vehicles share a plate or an entered VIN, deactivated ones included.
 * Every vehicle has one current owner, who is an active customer when the vehicle is added or moved.
 */
public interface VehicleService {

    /**
     * The vehicles list.
     *
     * @param search          part of the plate, ignoring spaces, dashes and upper/lower case ("sk1234" finds
     *                        "SK 1234 AB"), or part of the owner's full name in either order; empty for every vehicle
     * @param includeInactive {@code false}: active vehicles only; {@code true}: inactive ones too.
     *                        An inactive customer's active vehicles are always listed.
     * @param pageable        the page; sorted by plate unless the request sorts by {@code plate}, {@code make},
     *                        {@code model}, {@code year} or {@code owner}
     */
    Page<VehicleResponse> findAll(String search, boolean includeInactive, Pageable pageable);

    /**
     * The plate lookup, for mechanics and the admin alike: no owner and no notes in the results.
     *
     * @param plate           part of the plate, ignoring spaces, dashes and upper/lower case ("sk1234" finds
     *                        "SK 1234 AB"); any other character is matched as typed. Plate only, never the owner's
     *                        name. With nothing left once spaces and dashes are removed, the page is empty.
     * @param includeInactive {@code false}: active vehicles only; {@code true}: inactive ones too.
     *                        An inactive customer's active vehicles are always found.
     * @param pageable        the page; always sorted by plate without spaces and dashes
     * @throws mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException when the request asks for any order
     */
    Page<VehicleLookupResponse> lookup(String plate, boolean includeInactive, Pageable pageable);

    /** One vehicle as the plate lookup shows it, without its owner and notes. Deactivated ones included. */
    VehicleLookupResponse lookupById(Long id);

    /**
     * The vehicles a work order can be opened for: the active ones with an active owner. A car that's already in the
     * shop is there too, marked.
     *
     * @param search   part of the plate or of the owner's name, as in the vehicles list; empty for every such vehicle
     * @param pageable the page; always sorted by plate without spaces and dashes
     * @throws mk.ukim.finki.autocare.model.exceptions.SortNotSupportedException when the request asks for any order
     */
    Page<VehicleChoiceResponse> findForWorkOrder(String search, Pageable pageable);

    /** A vehicle with its owner, deactivated ones included. */
    VehicleResponse findById(Long id);

    /** Adds a vehicle for an active customer. */
    VehicleResponse add(NewVehicleDto dto);

    /** Changes a vehicle's own fields; the owner stays. */
    VehicleResponse edit(Long id, VehicleDto dto);

    /**
     * Moves the vehicle to another owner, who must be an active customer. Its history stays with it. Refused while the
     * car is in the shop or has an open booking.
     */
    VehicleResponse changeOwner(Long id, OwnerChangeDto dto);

    /** Deletes a vehicle that has no work orders, cancelled ones included. */
    void delete(Long id);

    /** Hides the vehicle from the list; works for any vehicle, used or not, that isn't in the shop or booked. */
    VehicleResponse deactivate(Long id);

    VehicleResponse reactivate(Long id);
}
