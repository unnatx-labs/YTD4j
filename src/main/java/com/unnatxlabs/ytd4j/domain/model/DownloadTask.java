package com.unnatxlabs.ytd4j.domain.model;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable snapshot of a queued, active, or finished download task with state-machine transition guards.
 */
public record DownloadTask(
        String id,
        DownloadSelection selection,
        DownloadStatus status,
        DownloadProgress progress,
        Path outputFile,
        String errorMessage,
        Instant createdAt,
        Instant completedAt
) {
    public DownloadTask {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(selection, "selection must not be null");
        Objects.requireNonNull(status, "status must not be null");
        progress = Objects.requireNonNullElse(progress, DownloadProgress.initial());
        errorMessage = Objects.requireNonNullElse(errorMessage, "").trim();
        createdAt = Objects.requireNonNullElse(createdAt, Instant.now());
    }

    public static DownloadTask create(DownloadSelection selection) {
        return new DownloadTask(
                UUID.randomUUID().toString(),
                selection,
                DownloadStatus.QUEUED,
                DownloadProgress.initial(),
                null,
                "",
                Instant.now(),
                null
        );
    }

    public DownloadTask startDownloading() {
        ensureTransition(DownloadStatus.DOWNLOADING);
        return new DownloadTask(
                id,
                selection,
                DownloadStatus.DOWNLOADING,
                DownloadProgress.starting(),
                null,
                "",
                createdAt,
                null
        );
    }

    public DownloadTask withProgress(DownloadProgress newProgress) {
        Objects.requireNonNull(newProgress, "newProgress must not be null");
        DownloadStatus nextStatus = newProgress.postProcessing()
                ? DownloadStatus.POST_PROCESSING
                : status;
        if (nextStatus != status) {
            ensureTransition(nextStatus);
        }
        return new DownloadTask(id, selection, nextStatus, newProgress, outputFile, errorMessage, createdAt, completedAt);
    }

    public DownloadTask markCompleted(Path resolvedOutputFile) {
        ensureTransition(DownloadStatus.COMPLETED);
        return new DownloadTask(
                id,
                selection,
                DownloadStatus.COMPLETED,
                DownloadProgress.completed(),
                resolvedOutputFile,
                "",
                createdAt,
                Instant.now()
        );
    }

    public DownloadTask markFailed(String reason) {
        ensureTransition(DownloadStatus.FAILED);
        String msg = (reason == null || reason.isBlank()) ? "Download failed" : reason.trim();
        return new DownloadTask(
                id,
                selection,
                DownloadStatus.FAILED,
                progress,
                null,
                msg,
                createdAt,
                Instant.now()
        );
    }

    public DownloadTask markCancelled() {
        ensureTransition(DownloadStatus.CANCELLED);
        return new DownloadTask(
                id,
                selection,
                DownloadStatus.CANCELLED,
                new DownloadProgress(progress.percent(), progress.downloadedBytes(), progress.totalBytes(), -1, -1, false, "Cancelled"),
                null,
                "",
                createdAt,
                Instant.now()
        );
    }

    public DownloadTask requeue() {
        ensureTransition(DownloadStatus.QUEUED);
        return new DownloadTask(
                id,
                selection,
                DownloadStatus.QUEUED,
                DownloadProgress.initial(),
                null,
                "",
                createdAt,
                null
        );
    }

    private void ensureTransition(DownloadStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Invalid download state transition: " + status + " -> " + target);
        }
    }
}
