package mk.ukim.finki.autocare.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import mk.ukim.finki.autocare.model.validation.ValidPhone;

/**
 * A new customer, or a customer's edited fields. Spaces at the ends are removed and runs of spaces in the names
 * become one; an empty optional field is saved as empty. The phone is stored normalised, for example
 * "070 123 456" as "+38970123456".
 *
 * @param email optional; if entered, it must look like name@domain.tld ("ana@mail" is refused)
 */
public record CustomerDto(
        @NotBlank(message = "Внесете име.")
        @Size(max = 50, message = "Името може да има најмногу 50 знаци.")
        String firstName,

        @NotBlank(message = "Внесете презиме.")
        @Size(max = 50, message = "Презимето може да има најмногу 50 знаци.")
        String lastName,

        @ValidPhone
        String phone,

        @Size(max = 100, message = "Е-поштата може да има најмногу 100 знаци.")
        @Pattern(regexp = "\\s*(?:[^@\\s]+@[^@\\s]+\\.[^@\\s]+)?\\s*",
                message = "Внесете е-пошта како ana@mail.mk.")
        String email,

        @Size(max = 200, message = "Адресата може да има најмногу 200 знаци.")
        String address,

        @Size(max = 2000, message = "Забелешките може да имаат најмногу 2000 знаци.")
        String notes
) {
}
