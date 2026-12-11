package mk.ukim.finki.autocare.web.rest;

import lombok.extern.slf4j.Slf4j;
import mk.ukim.finki.autocare.model.dto.ApiErrorResponse;
import mk.ukim.finki.autocare.model.exceptions.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Turns every error into {@link ApiErrorResponse}: a fixed English code plus a Macedonian message.
 * Unexpected errors get a general message; their details go to the server log only.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    static final String VALIDATION_FAILED = "Проверете ги означените полиња.";
    static final String INVALID_REQUEST = "Барањето не е во очекуваниот облик.";
    static final String NOT_FOUND = "Бараната адреса не постои.";
    static final String INTERNAL_ERROR = "Настана неочекувана грешка. Обидете се повторно.";

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiErrorResponse> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiErrorResponse(ex.getCode(), ex.getMessage(), Map.of(), ex.getDetails()));
    }

    /** A request body failed its field rules (@NotBlank, @Size, ...): one message per field. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidBody(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(new ApiErrorResponse("VALIDATION_FAILED", VALIDATION_FAILED, fieldErrors, Map.of()));
    }

    /** A request parameter or path variable failed its rules. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidParameters(HandlerMethodValidationException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> result.getResolvableErrors().forEach(error ->
                fieldErrors.putIfAbsent(result.getMethodParameter().getParameterName(), error.getDefaultMessage())));
        return ResponseEntity.badRequest()
                .body(new ApiErrorResponse("VALIDATION_FAILED", VALIDATION_FAILED, fieldErrors, Map.of()));
    }

    /** The body isn't valid JSON, or a value has the wrong type. */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiErrorResponse> handleUnreadable(Exception ex) {
        return ResponseEntity.badRequest().body(ApiErrorResponse.of("INVALID_REQUEST", INVALID_REQUEST));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleOther(Exception ex) {
        // Spring's own web errors (unknown address, wrong HTTP method, missing parameter) carry their status.
        if (ex instanceof ErrorResponse errorResponse && !errorResponse.getStatusCode().is5xxServerError()) {
            HttpStatusCode status = errorResponse.getStatusCode();
            ApiErrorResponse body = status.value() == HttpStatus.NOT_FOUND.value()
                    ? ApiErrorResponse.of("NOT_FOUND", NOT_FOUND)
                    : ApiErrorResponse.of("INVALID_REQUEST", INVALID_REQUEST);
            return ResponseEntity.status(status).body(body);
        }
        log.error("Unexpected error", ex);
        return ResponseEntity.internalServerError().body(ApiErrorResponse.of("INTERNAL_ERROR", INTERNAL_ERROR));
    }
}
