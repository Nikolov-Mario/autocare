package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * A car that is booked to come in. The customer isn't sent: it is whoever owns the vehicle now.
 *
 * @param vehicleId   an active vehicle of an active customer
 * @param scheduledAt when the car is dropped off, by the shop's clock, for example "2026-12-28T09:00"
 * @param reason      why the car comes in, for example "Чука напред лево при кочење"
 * @param mechanicId  optional; an active mechanic or the admin
 */
public record NewBookingDto(
        @NotNull(message = "Изберете возило.")
        Long vehicleId,

        @NotNull(message = "Внесете датум и време.")
        LocalDateTime scheduledAt,

        @NotBlank(message = "Внесете причина за доаѓањето.")
        @Size(max = 500, message = "Причината може да има најмногу 500 знаци.")
        String reason,

        Long mechanicId
) {
}
