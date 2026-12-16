package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A new make, or a make's new name. Spaces at the ends are removed and runs of spaces become one. */
public record MakeDto(
        @NotBlank(message = "Внесете име на марката.")
        @Size(max = 50, message = "Името на марката може да има најмногу 50 знаци.")
        String name
) {
}
