package com.unnatxlabs.ytd4j.domain.exception;

/**
 * Base runtime exception for domain and application errors in YTD4j.
 */
public class Ytd4jException extends RuntimeException {

    public Ytd4jException(String message) {
        super(message);
    }

    public Ytd4jException(String message, Throwable cause) {
        super(message, cause);
    }
}
