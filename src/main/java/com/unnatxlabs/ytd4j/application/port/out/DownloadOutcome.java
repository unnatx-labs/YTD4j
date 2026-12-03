package com.unnatxlabs.ytd4j.application.port.out;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Outcome returned when a single media download process finishes or terminates.
 */
public record DownloadOutcome(
        boolean success,
        boolean cancelled,
        Path outputFile,
        String errorMessage
) {
    public DownloadOutcome {
        errorMessage = Objects.requireNonNullElse(errorMessage, "").trim();
    }

    public static DownloadOutcome completed(Path outputFile) {
        return new DownloadOutcome(true, false, outputFile, "");
    }

    public static DownloadOutcome ofCancelled() {
        return new DownloadOutcome(false, true, null, "");
    }

    public static DownloadOutcome failed(String errorMessage) {
        return new DownloadOutcome(false, false, null, errorMessage);
    }
}
