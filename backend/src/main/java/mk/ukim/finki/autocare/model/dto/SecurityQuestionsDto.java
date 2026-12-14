package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The admin's two recovery questions with their answers.
 *
 * @param currentPassword needed when the admin already has questions and changes them in My profile;
 *                        not on the forced setup right after login, where it may be left empty
 */
public record SecurityQuestionsDto(
        String currentPassword,

        @NotNull(message = "Изберете прашање.")
        Long question1Id,

        @NotBlank(message = "Внесете одговор.")
        @Size(max = 100, message = "Одговорот може да има најмногу 100 знаци.")
        String answer1,

        @NotNull(message = "Изберете прашање.")
        Long question2Id,

        @NotBlank(message = "Внесете одговор.")
        @Size(max = 100, message = "Одговорот може да има најмногу 100 знаци.")
        String answer2
) {
}
