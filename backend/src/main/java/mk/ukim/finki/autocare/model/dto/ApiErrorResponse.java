package mk.ukim.finki.autocare.model.dto;

import java.util.Map;

/**
 * The one shape of every error the API returns.
 *
 * @param code        fixed English code the frontend can act on, for example {@code VALIDATION_FAILED}
 * @param message     Macedonian text, shown to the user as it is
 * @param fieldErrors Macedonian message per form field, shown under that field; empty when none
 * @param details     extra data for the frontend, for example the id of an existing record; empty when none
 */
public record ApiErrorResponse(
        String code,
        String message,
        Map<String, String> fieldErrors,
        Map<String, Object> details
) {

    public static ApiErrorResponse of(String code, String message) {
        return new ApiErrorResponse(code, message, Map.of(), Map.of());
    }
}
