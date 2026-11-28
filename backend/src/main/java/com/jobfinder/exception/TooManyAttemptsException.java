package com.jobfinder.exception;

import org.springframework.http.HttpStatus;

/** Too many failed logins in a short time (HTTP 429). */
public class TooManyAttemptsException extends ApiException {
    public TooManyAttemptsException(long waitSeconds) {
        super(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
                "Too many failed sign-in attempts. Please wait about " + Math.max(1, (waitSeconds + 59) / 60) + " minute(s) and try again.");
    }
}
