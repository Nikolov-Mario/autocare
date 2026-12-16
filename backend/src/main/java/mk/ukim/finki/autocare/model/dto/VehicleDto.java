package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mk.ukim.finki.autocare.model.enumerations.FuelType;
import mk.ukim.finki.autocare.model.validation.ValidPlate;
import mk.ukim.finki.autocare.model.validation.ValidVin;

/**
 * A vehicle's edited fields. The owner isn't one of them: it's changed through its own call.
 * <p>
 * The plate is stored in upper case with runs of spaces made one ("sk  1234-ab" → "SK 1234-AB"); the VIN in
 * upper case without spaces, an empty one as empty; the model with spaces at the ends removed and runs of
 * spaces made one, in the case typed; notes with spaces at the ends removed, empty ones as empty.
 *
 * @param makeId   a make from the catalog
 * @param year     from 1950 to next year, checked by the service
 * @param vin      optional; 17 characters without I, O and Q
 * @param fuelType optional
 */
public record VehicleDto(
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
}
