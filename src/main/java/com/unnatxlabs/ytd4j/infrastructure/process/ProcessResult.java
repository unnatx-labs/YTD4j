package com.unnatxlabs.ytd4j.infrastructure.process;

import java.time.Duration;
import java.util.Objects;

/**
 * Captured outcome of a completed or cancelled CLI process execution.
 */
public record ProcessResult(
        int exitCode,
        String stdout,
        String stderr,
        boolean cancelled,
        boolean timedOut,
        Duration duration
) {
    public ProcessResult {
        stdout = Objects.requireNonNullElse(stdout, "");
        stderr = Objects.requireNonNullElse(stderr, "");
        duration = Objects.requireNonNullElse(duration, Duration.ZERO);
    }

    public boolean isSuccess() {
        return !cancelled && !timedOut && exitCode == 0;
    }
}
