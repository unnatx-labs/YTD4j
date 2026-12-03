package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Immutable live progress snapshot for an active download task.
 */
public record DownloadProgress(
        double percent,
        long downloadedBytes,
        long totalBytes,
        double speedBytesPerSec,
        long etaSeconds,
        boolean postProcessing,
        String stage
) {
    public DownloadProgress {
        if (percent > 100.0) {
            percent = 100.0;
        }
        stage = Objects.requireNonNullElse(stage, "").trim();
    }

    public static DownloadProgress initial() {
        return new DownloadProgress(0.0, 0L, -1L, -1.0, -1L, false, "Waiting in queue...");
    }

    public static DownloadProgress starting() {
        return new DownloadProgress(-1.0, 0L, -1L, -1.0, -1L, false, "Starting yt-dlp...");
    }

    public static DownloadProgress postProcessing(String stage) {
        return new DownloadProgress(-1.0, 0L, -1L, -1.0, -1L, true,
                (stage == null || stage.isBlank()) ? "Post-processing with ffmpeg..." : stage);
    }

    public static DownloadProgress completed() {
        return new DownloadProgress(100.0, 0L, -1L, -1.0, 0L, false, "Completed");
    }

    public boolean isIndeterminate() {
        return postProcessing || percent < 0.0;
    }

    public String formattedSummary() {
        if (postProcessing) {
            return stage.isBlank() ? "Post-processing with ffmpeg..." : stage;
        }
        StringBuilder sb = new StringBuilder();
        if (percent >= 0.0) {
            sb.append(String.format("%.1f%%", percent));
        }
        if (downloadedBytes > 0) {
            if (!sb.isEmpty()) {
                sb.append("  ·  ");
            }
            sb.append(formatBytes(downloadedBytes));
            if (totalBytes > 0) {
                sb.append(" / ").append(formatBytes(totalBytes));
            }
        }
        if (speedBytesPerSec > 0) {
            if (!sb.isEmpty()) {
                sb.append("  ·  ");
            }
            sb.append(formatBytes(Math.round(speedBytesPerSec))).append("/s");
        }
        if (etaSeconds >= 0) {
            if (!sb.isEmpty()) {
                sb.append("  ·  ");
            }
            sb.append("ETA ").append(MediaItem.formatSeconds(etaSeconds));
        }
        return sb.isEmpty() ? stage : sb.toString();
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024.0) {
            return String.format("%.1f KB", kb);
        }
        double mb = kb / 1024.0;
        if (mb < 1024.0) {
            return String.format("%.1f MB", mb);
        }
        return String.format("%.2f GB", mb / 1024.0);
    }
}
