package com.jobfinder.exception;

import org.springframework.http.HttpStatus;

public class InvalidTransitionException extends ApiException {
    public InvalidTransitionException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_STATUS_TRANSITION", message);
    }
}
