package com.unnatxlabs.ytd4j.domain.model;

import java.util.List;
import java.util.Objects;

/**
 * Immutable metadata and flat entry list for a probed YouTube playlist.
 */
public record PlaylistInfo(
        String id,
        String title,
        String uploader,
        String webpageUrl,
        List<PlaylistEntry> entries
) {
    public PlaylistInfo {
        id = Objects.requireNonNullElse(id, "").trim();
        title = (title == null || title.isBlank()) ? "Untitled Playlist" : title.trim();
        uploader = Objects.requireNonNullElse(uploader, "Unknown Creator").trim();
        webpageUrl = Objects.requireNonNullElse(webpageUrl, "").trim();
        entries = entries == null ? List.of() : List.copyOf(entries);
    }

    public int count() {
        return entries.size();
    }
}
