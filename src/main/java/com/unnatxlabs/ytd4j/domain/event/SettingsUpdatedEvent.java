package com.unnatxlabs.ytd4j.domain.event;

import com.unnatxlabs.ytd4j.domain.model.AppSettings;

import java.time.Instant;
import java.util.Objects;

/**
 * Published whenever application settings are persisted.
 */
public record SettingsUpdatedEvent(AppSettings settings, Instant occurredAt) implements DomainEvent {

    public SettingsUpdatedEvent {
        Objects.requireNonNull(settings, "settings must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static SettingsUpdatedEvent of(AppSettings settings) {
        return new SettingsUpdatedEvent(settings, Instant.now());
    }
}
