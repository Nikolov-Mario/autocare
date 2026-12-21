package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A car that comes in without a booking. The customer isn't sent: it is whoever owns the vehicle now.
 *
 * @param vehicleId  an active vehicle of an active customer
 * @param reason     why the car comes in, for example "Чука напред лево при кочење"
 * @param mechanicId optional; an active mechanic or the admin
 */
public record NewWalkInDto(
        @NotNull(message = "Изберете возило.")
        Long vehicleId,

        @NotBlank(message = "Внесете причина за доаѓањето.")
        @Size(max = 500, message = "Причината може да има најмногу 500 знаци.")
        String reason,

        Long mechanicId
) {
}
