package mk.ukim.finki.autocare.model.exceptions;

import org.springframework.http.HttpStatus;

import java.util.Map;

/** Base class for errors answered with 400: invalid input. */
public abstract class BadRequestException extends ApiException {

    protected BadRequestException(String code, String message) {
        this(code, message, Map.of());
    }

    protected BadRequestException(String code, String message, Map<String, Object> details) {
        super(HttpStatus.BAD_REQUEST, code, message, details);
    }
}
