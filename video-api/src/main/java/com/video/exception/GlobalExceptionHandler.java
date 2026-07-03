package com.video.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice

public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getAllErrors().forEach(error -> {

            String fieldName = ((FieldError) error).getField();

            String message = error.getDefaultMessage();

            errors.put(fieldName, message);

        });

        Map<String, Object> response = new HashMap<>();
        response.put("status", 400);
        response.put("errors", errors);
        response.put("timestamp", LocalDateTime.now());

        log.warn("Validation failed: {}", errors);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST) // 400
                .body(response);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(
            BadCredentialsException ex) {

        log.warn("Failed login attempt: {}", ex.getMessage());

        Map<String, Object> response = new HashMap<>();
        response.put("status", 401);
        response.put("error", "Invalid email or password");
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED) // 401
                .body(response);
    }

    @ExceptionHandler(RuntimeException.class)

    public ResponseEntity<Map<String, Object>> handleRuntimeException(
            RuntimeException ex) {

        log.error("Runtime exception: {}", ex.getMessage());
        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;

        if (ex.getMessage() != null) {
            if (ex.getMessage().contains("already") ||
                    ex.getMessage().contains("exists")) {
                status = HttpStatus.CONFLICT; // 409 — resource already exists
            } else if (ex.getMessage().contains("not found") ||
                    ex.getMessage().contains("Not found")) {
                status = HttpStatus.NOT_FOUND; // 404 — resource doesn't exist
            } else if (ex.getMessage().contains("Unauthorized") ||
                    ex.getMessage().contains("not allowed")) {
                status = HttpStatus.FORBIDDEN; // 403 — no permission
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("status", status.value());
        response.put("error", ex.getMessage());
        response.put("timestamp", LocalDateTime.now());

        return ResponseEntity.status(status).body(response);
        // Examples:
        // "Email already in use" → 409 Conflict
        // "Video not found" → 404 Not Found
        // "not allowed" → 403 Forbidden
    }
}
