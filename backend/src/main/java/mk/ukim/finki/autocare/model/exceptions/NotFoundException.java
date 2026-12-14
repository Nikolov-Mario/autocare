package mk.ukim.finki.autocare.model.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Base class for errors answered with 404: a record that doesn't exist. */
public abstract class NotFoundException extends ApiException {

    protected NotFoundException(String code, String message) {
        this(code, message, Map.of());
    }

    protected NotFoundException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.NOT_FOUND, code, message, details);
    }

    /** An error that belongs to one form field, shown under that field. */
    protected NotFoundException(String code, String message, Map<String, Object> details, String field) {
        super(HttpStatus.NOT_FOUND, code, message, details, field);
    }
}
