package mk.ukim.finki.autocare.web.rest;

import lombok.extern.slf4j.Slf4j;
import mk.ukim.finki.autocare.model.dto.ApiErrorResponse;
import mk.ukim.finki.autocare.model.exceptions.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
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

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiErrorResponse> handleApiException(ApiException ex) {
        Map<String, String> fieldErrors = ex.getField() == null ? Map.of() : Map.of(ex.getField(), ex.getMessage());
        return ResponseEntity.status(ex.getStatus())
                .body(new ApiErrorResponse(ex.getCode(), ex.getMessage(), fieldErrors, ex.getDetails()));
    }

    /** A request body failed its field rules (@NotBlank, @Size, ...): one message per field. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidBody(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.badRequest()
                .body(new ApiErrorResponse("VALIDATION_FAILED", ErrorMessages.VALIDATION_FAILED, fieldErrors, Map.of()));
    }

    /** A request parameter or path variable failed its rules. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidParameters(HandlerMethodValidationException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> result.getResolvableErrors().forEach(error ->
                fieldErrors.putIfAbsent(result.getMethodParameter().getParameterName(), error.getDefaultMessage())));
        return ResponseEntity.badRequest()
                .body(new ApiErrorResponse("VALIDATION_FAILED", ErrorMessages.VALIDATION_FAILED, fieldErrors, Map.of()));
    }

    /** The body isn't valid JSON, or a value has the wrong type. */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiErrorResponse> handleUnreadable(Exception ex) {
        return ResponseEntity.badRequest().body(ApiErrorResponse.of("INVALID_REQUEST", ErrorMessages.INVALID_REQUEST));
    }

    /** Login refused: wrong username or password. */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.of("BAD_CREDENTIALS", ErrorMessages.BAD_CREDENTIALS));
    }

    /** Login refused: right password, but the account is deactivated. */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiErrorResponse> handleDeactivated(DisabledException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.of("USER_DEACTIVATED", ErrorMessages.USER_DEACTIVATED));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiErrorResponse> handleUnauthenticated(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.of("UNAUTHORIZED", ErrorMessages.UNAUTHORIZED));
    }

    /** The user's role may not do this, for example a mechanic calling an admin-only endpoint. */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiErrorResponse.of("FORBIDDEN", ErrorMessages.FORBIDDEN));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleOther(Exception ex) {
        // Spring's own web errors (unknown address, wrong HTTP method, missing parameter) carry their status.
        if (ex instanceof ErrorResponse errorResponse && !errorResponse.getStatusCode().is5xxServerError()) {
            HttpStatusCode status = errorResponse.getStatusCode();
            ApiErrorResponse body = status.value() == HttpStatus.NOT_FOUND.value()
                    ? ApiErrorResponse.of("NOT_FOUND", ErrorMessages.NOT_FOUND)
                    : ApiErrorResponse.of("INVALID_REQUEST", ErrorMessages.INVALID_REQUEST);
            return ResponseEntity.status(status).body(body);
        }
        log.error("Unexpected error", ex);
        return ResponseEntity.internalServerError()
                .body(ApiErrorResponse.of("INTERNAL_ERROR", ErrorMessages.INTERNAL_ERROR));
    }
}
