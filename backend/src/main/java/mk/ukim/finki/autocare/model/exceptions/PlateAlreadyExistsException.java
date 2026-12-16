package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Vehicle;

/**
 * No two vehicles share a plate, deactivated ones included; plates are compared without spaces and dashes, so
 * "sk-1234-ab" is the same plate as "SK 1234 AB". The message names the vehicle that has it and its owner, and
 * {@code details} carries its id, plate and whether it's inactive, so the form can link to it or offer to
 * reactivate it instead of entering it again.
 */
public class PlateAlreadyExistsException extends ConflictException {

    public PlateAlreadyExistsException(Vehicle existing) {
        super("PLATE_ALREADY_EXISTS", DuplicateVehicles.message(existing, "веќе ја има оваа табличка"),
                DuplicateVehicles.details(existing), "plate");
    }
}
