package com.jobfinder.exception;

import java.time.Instant;
import java.util.Map;

/** The one error body every failing request returns. No stack traces, secrets or raw database errors. */
public record ErrorResponse(Instant timestamp, int status, String errorCode, String message, String path,
                            String correlationId, Map<String, String> fieldErrors) {
}
