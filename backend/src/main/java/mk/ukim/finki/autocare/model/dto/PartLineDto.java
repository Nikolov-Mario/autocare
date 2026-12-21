package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * One part in the work order's form. Spaces at the ends of the name are removed and runs of spaces become one.
 *
 * @param id       the saved part this line edits; empty for a new one
 * @param name     free text, for example "Масло 5W-30 (литри)"
 * @param quantity above 0 and at most 9999.99, with up to 2 decimal places. The database would round a third one
 *                 without an error, so it's refused here.
 */
public record PartLineDto(
        Long id,

        @NotBlank(message = "Внесете име на делот.")
        @Size(max = 100, message = "Името на делот може да има најмногу 100 знаци.")
        String name,

        @NotNull(message = "Внесете количина.")
        @Positive(message = "Количината мора да биде поголема од 0.")
        @Digits(integer = 4, fraction = 2, message = "Количината може да биде најмногу 9999,99, со најмногу 2 децимали.")
        BigDecimal quantity
) {
}
