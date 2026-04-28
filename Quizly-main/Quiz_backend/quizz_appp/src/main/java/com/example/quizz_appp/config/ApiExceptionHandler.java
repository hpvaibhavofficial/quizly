package com.example.quizz_appp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException e) {
        log.warn("Bad request: {}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(Map.of("error", "Bad request", "message", e.getMessage() != null ? e.getMessage() : ""));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<Map<String, String>> handleSecurity(SecurityException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Unauthorized", "message", e.getMessage() != null ? e.getMessage() : ""));
    }

    /**
     * Common after room create: VARCHAR too short, unknown column, duplicate key — log full cause for ops.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrity(DataIntegrityViolationException e) {
        Throwable root = e.getMostSpecificCause();
        log.error("Data integrity violation: {}", root.getMessage(), e);
        Map<String, String> body = new LinkedHashMap<>();
        body.put("error", "Database constraint");
        String hint = root.getMessage() != null ? root.getMessage() : e.getMessage();
        body.put("message", hint != null && hint.length() > 220 ? hint.substring(0, 220) + "…" : (hint != null ? hint : ""));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /** e.g. PATCH /me when principal has no DB row — surfaces message instead of empty 500 body */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleIllegalState(IllegalStateException e) {
        log.error("Illegal state: {}", e.getMessage(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "Server error",
                        "message", e.getMessage() != null ? e.getMessage() : ""));
    }
}
