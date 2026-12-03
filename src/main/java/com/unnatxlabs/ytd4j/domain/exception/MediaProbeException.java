package com.unnatxlabs.ytd4j.domain.exception;

/**
 * Thrown when probing metadata or formats for a URL fails.
 */
public class MediaProbeException extends Ytd4jException {

    public MediaProbeException(String message) {
        super(message);
    }

    public MediaProbeException(String message, Throwable cause) {
        super(message, cause);
    }
}
