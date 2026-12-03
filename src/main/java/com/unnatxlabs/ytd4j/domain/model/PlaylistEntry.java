package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Lightweight entry representing one video inside a flat-probed playlist.
 */
public record PlaylistEntry(
        int index,
        String id,
        String title,
        String url,
        String uploader,
        long durationSeconds,
        String thumbnailUrl
) {
    public PlaylistEntry {
        id = Objects.requireNonNullElse(id, "").trim();
        title = (title == null || title.isBlank()) ? "Untitled Video #" + index : title.trim();
        url = Objects.requireNonNullElse(url, "").trim();
        uploader = Objects.requireNonNullElse(uploader, "").trim();
        thumbnailUrl = Objects.requireNonNullElse(thumbnailUrl, "").trim();
    }

    public String formattedDuration() {
        return MediaItem.formatSeconds(durationSeconds);
    }
}
