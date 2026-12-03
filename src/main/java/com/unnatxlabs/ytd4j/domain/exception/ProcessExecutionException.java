package com.unnatxlabs.ytd4j.domain.exception;

/**
 * Thrown when invoking or monitoring an external CLI process fails.
 */
public class ProcessExecutionException extends Ytd4jException {

    private final int exitCode;

    public ProcessExecutionException(String message) {
        super(message);
        this.exitCode = -1;
    }

    public ProcessExecutionException(String message, Throwable cause) {
        super(message, cause);
        this.exitCode = -1;
    }

    public ProcessExecutionException(String message, int exitCode) {
        super(message);
        this.exitCode = exitCode;
    }

    public int exitCode() {
        return exitCode;
    }
}
