package com.unnatxlabs.ytd4j.domain.event;

import com.unnatxlabs.ytd4j.domain.model.AppTheme;

import java.time.Instant;
import java.util.Objects;

/**
 * Published whenever the active application theme changes.
 */
public record ThemeChangedEvent(AppTheme theme, Instant occurredAt) implements DomainEvent {

    public ThemeChangedEvent {
        Objects.requireNonNull(theme, "theme must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static ThemeChangedEvent of(AppTheme theme) {
        return new ThemeChangedEvent(theme, Instant.now());
    }
}
