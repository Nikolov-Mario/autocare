package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.Vehicle;

/**
 * A vehicle as the forms that open a work order offer it. It carries owner fields, so it is never sent to a mechanic.
 *
 * @param plate  upper case, as stored, for example "SK 1234 AB"
 * @param make   the make's name, for example "Volkswagen"
 * @param owner  the current owner, always an active customer
 * @param inShop whether the car already has an unfinished work order in the shop; a walk-in for it is refused
 */
public record VehicleChoiceResponse(
        Long id,
        String plate,
        String make,
        String model,
        int year,
        VehicleOwnerResponse owner,
        boolean inShop
) {
    public static VehicleChoiceResponse from(Vehicle vehicle, boolean inShop) {
        return new VehicleChoiceResponse(vehicle.getId(), vehicle.getPlate(), vehicle.getMake().getName(),
                vehicle.getModel(), vehicle.getYear(), VehicleOwnerResponse.from(vehicle.getOwner()), inShop);
    }
}
