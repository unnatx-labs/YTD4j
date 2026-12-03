package com.unnatxlabs.ytd4j.domain.model;

import java.nio.file.Path;
import java.util.Objects;

/**
 * User-selected download specification produced from media preview or playlist selection.
 */
public record DownloadSelection(
        String title,
        String url,
        String thumbnailUrl,
        QualityPreset preset,
        String customFormatId,
        String outputContainer,
        Path outputDirectory
) {
    public DownloadSelection {
        title = (title == null || title.isBlank()) ? url : title.trim();
        Objects.requireNonNull(url, "url must not be null");
        if (url.isBlank()) {
            throw new IllegalArgumentException("url must not be blank");
        }
        thumbnailUrl = Objects.requireNonNullElse(thumbnailUrl, "").trim();
        preset = Objects.requireNonNullElse(preset, QualityPreset.BEST_VIDEO);
        customFormatId = Objects.requireNonNullElse(customFormatId, "").trim();
        outputContainer = Objects.requireNonNullElse(outputContainer, "").trim();
        Objects.requireNonNull(outputDirectory, "outputDirectory must not be null");
    }

    public boolean usesCustomFormat() {
        return !customFormatId.isBlank();
    }
}
