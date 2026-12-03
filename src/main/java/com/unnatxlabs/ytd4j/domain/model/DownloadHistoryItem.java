package com.unnatxlabs.ytd4j.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable persisted record of a completed download.
 */
public record DownloadHistoryItem(
        String id,
        String title,
        String url,
        String qualityLabel,
        String outputFilePath,
        long fileSizeBytes,
        Instant completedAt
) {
    public DownloadHistoryItem {
        id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id.trim();
        title = (title == null || title.isBlank()) ? "Untitled" : title.trim();
        url = Objects.requireNonNullElse(url, "").trim();
        qualityLabel = Objects.requireNonNullElse(qualityLabel, "").trim();
        outputFilePath = Objects.requireNonNullElse(outputFilePath, "").trim();
        completedAt = Objects.requireNonNullElse(completedAt, Instant.now());
    }

    public String formattedSize() {
        return fileSizeBytes > 0 ? DownloadProgress.formatBytes(fileSizeBytes) : "--";
    }
}
