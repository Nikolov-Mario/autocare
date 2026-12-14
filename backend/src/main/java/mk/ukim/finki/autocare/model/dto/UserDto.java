package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mk.ukim.finki.autocare.model.validation.ValidUsername;

/** The fields the admin can edit on any account, the admin's own included: the name and the username. */
public record UserDto(
        @NotBlank(message = "Внесете име и презиме.")
        @Size(max = 100, message = "Името може да има најмногу 100 знаци.")
        String name,

        @ValidUsername
        String username
) {
}
