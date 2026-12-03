package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Discriminated union representing the outcome of probing a URL (either a single video or a playlist).
 */
public sealed interface MediaProbeResult permits MediaProbeResult.SingleVideo, MediaProbeResult.Playlist {

    record SingleVideo(MediaItem item) implements MediaProbeResult {
        public SingleVideo {
            Objects.requireNonNull(item, "item must not be null");
        }
    }

    record Playlist(PlaylistInfo playlist) implements MediaProbeResult {
        public Playlist {
            Objects.requireNonNull(playlist, "playlist must not be null");
        }
    }
}
