package com.jobfinder.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;

/** Invalid input; carries one message per bad field. */
public class ValidationException extends ApiException {
    public ValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message);
    }

    public ValidationException(String message, Map<String, String> fieldErrors) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message, fieldErrors);
    }
}
