package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotNull;

/**
 * The vehicle's new owner.
 *
 * @param ownerId an active customer
 */
public record OwnerChangeDto(
        @NotNull(message = "Изберете сопственик.")
        Long ownerId
) {
}
