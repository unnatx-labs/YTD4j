package com.unnatxlabs.ytd4j.domain.event;

import java.time.Instant;
import java.util.Objects;

/**
 * Published to display transient status updates in the UI status bar.
 */
public record StatusMessageEvent(String message, Level level, Instant occurredAt) implements DomainEvent {

    public enum Level {
        INFO,
        SUCCESS,
        WARNING,
        ERROR
    }

    public StatusMessageEvent {
        Objects.requireNonNull(message, "message must not be null");
        Objects.requireNonNull(level, "level must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static StatusMessageEvent info(String message) {
        return new StatusMessageEvent(message, Level.INFO, Instant.now());
    }

    public static StatusMessageEvent success(String message) {
        return new StatusMessageEvent(message, Level.SUCCESS, Instant.now());
    }

    public static StatusMessageEvent warning(String message) {
        return new StatusMessageEvent(message, Level.WARNING, Instant.now());
    }

    public static StatusMessageEvent error(String message) {
        return new StatusMessageEvent(message, Level.ERROR, Instant.now());
    }
}
