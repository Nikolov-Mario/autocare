package mk.ukim.finki.autocare.model.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.Map;

/**
 * Root of the app's own errors. The global error handler turns each one into
 * {@code {code, message, fieldErrors, details}} with the HTTP status of its base class.
 * <ul>
 *   <li>{@code code}: a fixed English code the frontend can act on, for example {@code PHONE_ALREADY_EXISTS}</li>
 *   <li>{@code message}: Macedonian text, shown to the user as it is</li>
 *   <li>{@code details}: optional extra data, for example the id of an existing record</li>
 *   <li>{@code field}: optional name of the form field the error belongs to; the message is then also
 *       sent in {@code fieldErrors}, so the form shows it under that field</li>
 * </ul>
 * Each error case gets its own class extending one of the four base classes:
 * {@link BadRequestException}, {@link ForbiddenException}, {@link NotFoundException}, {@link ConflictException}.
 */
@Getter
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Map<String, Object> details;
    private final String field;

    protected ApiException(HttpStatus status, String code, String message, Map<String, Object> details) {
        this(status, code, message, details, null);
    }

    protected ApiException(HttpStatus status, String code, String message, Map<String, Object> details, String field) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details == null ? Map.of() : Map.copyOf(details);
        this.field = field;
    }
}
