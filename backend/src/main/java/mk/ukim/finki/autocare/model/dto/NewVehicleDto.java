package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mk.ukim.finki.autocare.model.enumerations.FuelType;
import mk.ukim.finki.autocare.model.validation.ValidPlate;
import mk.ukim.finki.autocare.model.validation.ValidVin;

/**
 * A new vehicle, with its owner. The fields are the same as in {@link VehicleDto}; the owner is changed later
 * through its own call, so the edit form has no owner.
 *
 * @param ownerId an active customer
 * @param plate   for example "sk  1234-ab", stored as "SK 1234-AB"
 * @param makeId  a make from the catalog
 * @param year    from 1950 to next year, checked by the service
 * @param vin     optional; 17 characters without I, O and Q, stored in upper case without spaces
 * @param fuelType optional
 */
public record NewVehicleDto(
        @NotNull(message = "Изберете сопственик.")
        Long ownerId,

        @ValidPlate
        String plate,

        @NotNull(message = "Изберете марка.")
        Long makeId,

        @NotBlank(message = "Внесете модел.")
        @Size(max = 50, message = "Моделот може да има најмногу 50 знаци.")
        String model,

        @NotNull(message = "Внесете година на производство.")
        Integer year,

        @ValidVin
        String vin,

        FuelType fuelType,

        @Size(max = 2000, message = "Забелешките може да имаат најмногу 2000 знаци.")
        String notes
) {

    /** The vehicle's own fields, without the owner. */
    public VehicleDto fields() {
        return new VehicleDto(this.plate, this.makeId, this.model, this.year, this.vin, this.fuelType, this.notes);
    }
}
