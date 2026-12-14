package mk.ukim.finki.autocare.model.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Base class for errors answered with 403: an action the user is not allowed to do. */
public abstract class ForbiddenException extends ApiException {

    protected ForbiddenException(String code, String message) {
        this(code, message, Map.of());
    }

    protected ForbiddenException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.FORBIDDEN, code, message, details);
    }

    /** An error that belongs to one form field, shown under that field. */
    protected ForbiddenException(String code, String message, Map<String, Object> details, String field) {
        super(HttpStatus.FORBIDDEN, code, message, details, field);
    }
}
