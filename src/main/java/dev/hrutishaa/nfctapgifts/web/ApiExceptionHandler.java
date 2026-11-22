package dev.hrutishaa.nfctapgifts.web;

import dev.hrutishaa.nfctapgifts.gift.GiftException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = GiftApiController.class)
public class ApiExceptionHandler {

    @ExceptionHandler(GiftException.class)
    public ResponseEntity<ApiError> gift(GiftException exception) {
        return ResponseEntity.status(status(exception.reason()))
                .body(new ApiError(code(exception.reason()), exception.getMessage(), null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException exception) {
        Map<String, String> fields = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error -> fields.putIfAbsent(
                error.getField(), error.getDefaultMessage() == null ? "invalid" : error.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(new ApiError("validation", "The gift could not be saved.", fields));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException exception) {
        return ResponseEntity.badRequest()
                .body(new ApiError("invalid_json", "The request body could not be read.", null));
    }

    private static HttpStatus status(GiftException.Reason reason) {
        return switch (reason) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case BAD_PASSPHRASE, UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case CONFLICT -> HttpStatus.CONFLICT;
            case VALIDATION -> HttpStatus.BAD_REQUEST;
            case EXPIRED -> HttpStatus.GONE;
        };
    }

    private static String code(GiftException.Reason reason) {
        return switch (reason) {
            case NOT_FOUND -> "not_found";
            case BAD_PASSPHRASE -> "bad_passphrase";
            case CONFLICT -> "conflict";
            case VALIDATION -> "validation";
            case EXPIRED -> "expired";
            case UNAUTHORIZED -> "unauthorized";
        };
    }
}
