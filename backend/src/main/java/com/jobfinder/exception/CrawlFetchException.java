package com.jobfinder.exception;

import org.springframework.http.HttpStatus;

public class CrawlFetchException extends ApiException {
    public CrawlFetchException(String message) {
        super(HttpStatus.BAD_GATEWAY, "CRAWL_FAILED", message);
    }
}
