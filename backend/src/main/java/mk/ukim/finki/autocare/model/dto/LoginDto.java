package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginDto(
        @NotBlank(message = "Внесете корисничко име.")
        String username,

        @NotBlank(message = "Внесете лозинка.")
        String password
) {
}
