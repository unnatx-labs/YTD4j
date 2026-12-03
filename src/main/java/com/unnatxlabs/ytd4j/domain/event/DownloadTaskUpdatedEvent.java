package com.unnatxlabs.ytd4j.domain.event;

import com.unnatxlabs.ytd4j.domain.model.DownloadTask;

import java.time.Instant;
import java.util.Objects;

/**
 * Published whenever a single download task's state or live progress changes.
 */
public record DownloadTaskUpdatedEvent(DownloadTask task, Instant occurredAt) implements DomainEvent {

    public DownloadTaskUpdatedEvent {
        Objects.requireNonNull(task, "task must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static DownloadTaskUpdatedEvent of(DownloadTask task) {
        return new DownloadTaskUpdatedEvent(task, Instant.now());
    }
}
