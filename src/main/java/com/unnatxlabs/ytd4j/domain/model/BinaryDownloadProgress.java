package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Progress snapshot while downloading or extracting a managed binary.
 */
public record BinaryDownloadProgress(
        BinaryTool tool,
        long bytesDownloaded,
        long totalBytes,
        String stage
) {
    public BinaryDownloadProgress {
        Objects.requireNonNull(tool, "tool must not be null");
        stage = Objects.requireNonNullElse(stage, "");
    }

    /**
     * Returns progress percentage in [0.0, 100.0], or -1.0 when total size is unknown.
     */
    public double percent() {
        if (totalBytes <= 0) {
            return -1.0;
        }
        return Math.min(100.0, (bytesDownloaded * 100.0) / totalBytes);
    }
}
