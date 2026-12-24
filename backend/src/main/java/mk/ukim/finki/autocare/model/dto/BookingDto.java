package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * What can be changed on a booking before the car comes. The mechanic is changed separately, with
 * {@link MechanicChangeDto}, as for a car in the shop.
 *
 * @param scheduledAt when the car is dropped off, by the shop's clock, for example "2026-12-28T09:00"
 * @param reason      why the car comes in, for example "Чука напред лево при кочење"
 */
public record BookingDto(
        @NotNull(message = "Внесете датум и време.")
        LocalDateTime scheduledAt,

        @NotBlank(message = "Внесете причина за доаѓањето.")
        @Size(max = 500, message = "Причината може да има најмногу 500 знаци.")
        String reason
) {
}
