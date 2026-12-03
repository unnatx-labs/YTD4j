package com.unnatxlabs.ytd4j.domain.event;

import com.unnatxlabs.ytd4j.domain.model.DownloadTask;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Published whenever tasks are added to, removed from, or cleared from the download queue.
 */
public record DownloadQueueChangedEvent(List<DownloadTask> tasks, Instant occurredAt) implements DomainEvent {

    public DownloadQueueChangedEvent {
        tasks = tasks == null ? List.of() : List.copyOf(tasks);
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static DownloadQueueChangedEvent of(List<DownloadTask> tasks) {
        return new DownloadQueueChangedEvent(tasks, Instant.now());
    }
}
