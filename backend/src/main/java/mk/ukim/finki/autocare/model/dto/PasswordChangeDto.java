package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import mk.ukim.finki.autocare.model.validation.ValidPassword;

/** A user changes their own password; the current one is asked for first. */
public record PasswordChangeDto(
        @NotBlank(message = "Внесете ја тековната лозинка.")
        String currentPassword,

        @ValidPassword
        String newPassword
) {
}
