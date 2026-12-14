package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;

/** "Forgot password?", first step: whose password. */
public record RecoveryQuestionsDto(
        @NotBlank(message = "Внесете корисничко име.")
        String username
) {
}
