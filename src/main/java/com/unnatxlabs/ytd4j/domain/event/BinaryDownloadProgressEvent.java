package com.unnatxlabs.ytd4j.domain.event;

import com.unnatxlabs.ytd4j.domain.model.BinaryDownloadProgress;

import java.time.Instant;
import java.util.Objects;

/**
 * Published periodically during managed binary download or extraction.
 */
public record BinaryDownloadProgressEvent(BinaryDownloadProgress progress, Instant occurredAt) implements DomainEvent {

    public BinaryDownloadProgressEvent {
        Objects.requireNonNull(progress, "progress must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static BinaryDownloadProgressEvent of(BinaryDownloadProgress progress) {
        return new BinaryDownloadProgressEvent(progress, Instant.now());
    }
}
