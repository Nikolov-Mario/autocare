package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * The work order's form, saved as a whole. Spaces at the ends of the texts are removed, and an empty field is saved
 * as empty. The reason, the mechanic and the status aren't part of it.
 *
 * @param editVersion     the number the form was loaded with. If someone has saved the form since, the work order
 *                        has another one by now and the edit is refused, so nobody's work is overwritten unnoticed.
 * @param mileageAtIntake optional; a whole number of km. A decimal is refused rather than cut off.
 * @param parts           every part on the work order: a saved one that isn't here is removed
 */
public record WorkOrderDto(
        @NotNull(message = "Недостасува верзијата на податоците што се менуваат.")
        Integer editVersion,

        @PositiveOrZero(message = "Километражата не може да биде негативна.")
        @Digits(integer = 7, fraction = 0, message = "Километражата мора да биде цел број, најмногу 9999999 km.")
        BigDecimal mileageAtIntake,

        @Size(max = 2000, message = "Извршената работа може да има најмногу 2000 знаци.")
        String workDone,

        @Size(max = 2000, message = "Забелешките може да имаат најмногу 2000 знаци.")
        String internalNotes,

        @NotNull(message = "Недостасува листата на делови.")
        List<@NotNull(message = "Внесете дел.") @Valid PartLineDto> parts
) {
}
