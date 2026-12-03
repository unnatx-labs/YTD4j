package com.unnatxlabs.ytd4j.domain.event;

import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;

import java.time.Instant;
import java.util.Objects;

/**
 * Published whenever yt-dlp / ffmpeg availability or version status changes.
 */
public record BinariesStatusChangedEvent(BinariesStatus status, Instant occurredAt) implements DomainEvent {

    public BinariesStatusChangedEvent {
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static BinariesStatusChangedEvent of(BinariesStatus status) {
        return new BinariesStatusChangedEvent(status, Instant.now());
    }
}
