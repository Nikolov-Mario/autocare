package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mk.ukim.finki.autocare.model.validation.ValidPassword;
import mk.ukim.finki.autocare.model.validation.ValidUsername;

/**
 * A new user account. It has no role field: every account the admin creates is a mechanic,
 * so a second admin can't be made.
 */
public record NewMechanicDto(
        @NotBlank(message = "Внесете име и презиме.")
        @Size(max = 100, message = "Името може да има најмногу 100 знаци.")
        String name,

        @ValidUsername
        String username,

        @ValidPassword
        String password
) {
}
