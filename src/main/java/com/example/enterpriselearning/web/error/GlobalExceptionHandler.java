package com.example.enterpriselearning.web.error;

import com.example.enterpriselearning.exception.BusinessException;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusiness(BusinessException exception) {
        return ResponseEntity.status(exception.status())
                .body(new ApiErrorResponse(
                        exception.getMessage(),
                        exception.code(),
                        exception.status().value(),
                        Instant.now(),
                        Map.of()
                ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getFieldErrors()) {
            fieldErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ApiErrorResponse(
                        "Validation failed",
                        "VALIDATION_ERROR",
                        HttpStatus.BAD_REQUEST.value(),
                        Instant.now(),
                        fieldErrors
                ));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(Exception exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiErrorResponse(
                "Access denied", "ACCESS_DENIED", 403, Instant.now(), Map.of()));
    }

//    @ExceptionHandler({HttpMessageNotReadableException.class,
//            MissingServletRequestParameterException.class,
//            HandlerMethodValidationException.class,
//            ConstraintViolationException.class})
//    public ResponseEntity<ApiErrorResponse> handleInvalidInput(Exception exception) {
//        return ResponseEntity.badRequest().body(new ApiErrorResponse(
//                "Invalid request", "VALIDATION_ERROR", 400, Instant.now(), Map.of()));
//    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(Exception exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiErrorResponse(
                "Resource not found", "NOT_FOUND", 404, Instant.now(), Map.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnhandled(Exception exception) {
        log.error("Unhandled error", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiErrorResponse(
                        "Internal server error",
                        "INTERNAL_ERROR",
                        HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        Instant.now(),
                        Map.of()
                ));
    }
}

