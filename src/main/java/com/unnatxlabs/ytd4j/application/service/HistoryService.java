package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.ManageHistoryUseCase;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.HistoryRepositoryPort;
import com.unnatxlabs.ytd4j.domain.event.HistoryChangedEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;
import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure Java application service managing persisted download history (newest-first, bounded size).
 */
public final class HistoryService implements ManageHistoryUseCase {

    private static final Logger log = LoggerFactory.getLogger(HistoryService.class);
    static final int MAX_HISTORY_ENTRIES = 500;

    private final HistoryRepositoryPort repository;
    private final EventBusPort eventBus;
    private final Object lock = new Object();
    private final List<DownloadHistoryItem> items;

    public HistoryService(HistoryRepositoryPort repository, EventBusPort eventBus) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus must not be null");
        this.items = new ArrayList<>(repository.loadAll());
    }

    @Override
    public List<DownloadHistoryItem> getHistory() {
        synchronized (lock) {
            return List.copyOf(items);
        }
    }

    @Override
    public void recordCompletion(DownloadTask completedTask) {
        Objects.requireNonNull(completedTask, "completedTask must not be null");

        DownloadSelection sel = completedTask.selection();
        Path outputFile = completedTask.outputFile();
        String pathStr = outputFile != null ? outputFile.toString() : sel.outputDirectory().toString();
        long size = resolveFileSize(outputFile);
        String quality = sel.usesCustomFormat()
                ? "Format " + sel.customFormatId()
                : sel.preset().displayName();

        DownloadHistoryItem entry = new DownloadHistoryItem(
                UUID.randomUUID().toString(),
                sel.title(),
                sel.url(),
                quality,
                pathStr,
                size,
                completedTask.completedAt() != null ? completedTask.completedAt() : Instant.now()
        );

        List<DownloadHistoryItem> snapshot;
        synchronized (lock) {
            items.addFirst(entry);
            while (items.size() > MAX_HISTORY_ENTRIES) {
                items.removeLast();
            }
            snapshot = List.copyOf(items);
            repository.saveAll(snapshot);
        }

        log.debug("Recorded completed download in history: {}", entry.title());
        eventBus.publish(HistoryChangedEvent.of(snapshot));
    }

    @Override
    public void removeEntry(String id) {
        if (id == null || id.isBlank()) {
            return;
        }
        List<DownloadHistoryItem> snapshot;
        boolean removed;
        synchronized (lock) {
            removed = items.removeIf(item -> item.id().equals(id));
            snapshot = List.copyOf(items);
            if (removed) {
                repository.saveAll(snapshot);
            }
        }
        if (removed) {
            eventBus.publish(HistoryChangedEvent.of(snapshot));
        }
    }

    @Override
    public void clearHistory() {
        List<DownloadHistoryItem> snapshot;
        synchronized (lock) {
            if (items.isEmpty()) {
                return;
            }
            items.clear();
            snapshot = List.of();
            repository.saveAll(snapshot);
        }
        eventBus.publish(HistoryChangedEvent.of(snapshot));
        eventBus.publish(StatusMessageEvent.info("Download history cleared"));
    }

    private static long resolveFileSize(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return -1L;
        }
        try {
            return Files.size(path);
        } catch (IOException ex) {
            return -1L;
        }
    }
}
