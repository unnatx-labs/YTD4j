package com.unnatxlabs.ytd4j.domain.exception;

/**
 * Thrown when downloading, extracting, or verifying yt-dlp or ffmpeg binaries fails.
 */
public class BinaryManagementException extends Ytd4jException {

    public BinaryManagementException(String message) {
        super(message);
    }

    public BinaryManagementException(String message, Throwable cause) {
        super(message, cause);
    }
}
