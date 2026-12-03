package com.unnatxlabs.ytd4j.domain.event;

import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Published whenever the persisted download history changes.
 */
public record HistoryChangedEvent(List<DownloadHistoryItem> items, Instant occurredAt) implements DomainEvent {

    public HistoryChangedEvent {
        items = items == null ? List.of() : List.copyOf(items);
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public static HistoryChangedEvent of(List<DownloadHistoryItem> items) {
        return new HistoryChangedEvent(items, Instant.now());
    }
}
