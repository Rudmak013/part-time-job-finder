package com.jobfinder.exception;

import org.springframework.http.HttpStatus;

public class DataImportException extends ApiException {
    public DataImportException(String message) {
        super(HttpStatus.UNPROCESSABLE_ENTITY, "DATA_IMPORT_FAILED", message);
    }
}
