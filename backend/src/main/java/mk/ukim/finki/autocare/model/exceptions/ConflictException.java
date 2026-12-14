package mk.ukim.finki.autocare.model.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Base class for errors answered with 409: duplicates and status moves that aren't allowed. */
public abstract class ConflictException extends ApiException {

    protected ConflictException(String code, String message) {
        this(code, message, Map.of());
    }

    protected ConflictException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.CONFLICT, code, message, details);
    }

    /** An error that belongs to one form field, shown under that field. */
    protected ConflictException(String code, String message, Map<String, Object> details, String field) {
        super(HttpStatus.CONFLICT, code, message, details, field);
    }
}
