package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mk.ukim.finki.autocare.model.validation.ValidPassword;

/** "Forgot password?", second step: both answers and the new password. */
public record RecoveryResetDto(
        @NotBlank(message = "Внесете корисничко име.")
        String username,

        @NotBlank(message = "Внесете одговор.")
        @Size(max = 100, message = "Одговорот може да има најмногу 100 знаци.")
        String answer1,

        @NotBlank(message = "Внесете одговор.")
        @Size(max = 100, message = "Одговорот може да има најмногу 100 знаци.")
        String answer2,

        @ValidPassword
        String newPassword
) {
}
