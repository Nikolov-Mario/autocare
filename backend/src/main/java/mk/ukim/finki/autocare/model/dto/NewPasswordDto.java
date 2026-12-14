package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.validation.ValidPassword;

/** A new password the admin sets for a mechanic. */
public record NewPasswordDto(
        @ValidPassword
        String newPassword
) {
}
