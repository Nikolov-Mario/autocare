package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Vehicle;

/**
 * An entered VIN is unique, deactivated vehicles included. The message names the vehicle that has it and its
 * owner, and {@code details} carries its id, plate and whether it's inactive, as for a duplicate plate.
 */
public class VinAlreadyExistsException extends ConflictException {

    public VinAlreadyExistsException(Vehicle existing) {
        super("VIN_ALREADY_EXISTS", DuplicateVehicles.message(existing, "веќе го има овој број на шасија"),
                DuplicateVehicles.details(existing), "vin");
    }
}
