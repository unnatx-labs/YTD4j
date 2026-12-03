package com.unnatxlabs.ytd4j.domain.model;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Immutable metadata and discovered formats for a single probed video.
 */
public record MediaItem(
        String id,
        String title,
        String uploader,
        String webpageUrl,
        String thumbnailUrl,
        long durationSeconds,
        long viewCount,
        boolean live,
        List<VideoFormat> formats
) {
    public MediaItem {
        id = Objects.requireNonNullElse(id, "").trim();
        title = (title == null || title.isBlank()) ? "Untitled Video" : title.trim();
        uploader = Objects.requireNonNullElse(uploader, "Unknown Channel").trim();
        webpageUrl = Objects.requireNonNullElse(webpageUrl, "").trim();
        thumbnailUrl = Objects.requireNonNullElse(thumbnailUrl, "").trim();
        formats = formats == null ? List.of() : List.copyOf(formats);
    }

    public String formattedDuration() {
        if (live) {
            return "LIVE";
        }
        return formatSeconds(durationSeconds);
    }

    public List<VideoFormat> videoFormats() {
        return formats.stream()
                .filter(VideoFormat::hasVideo)
                .sorted(Comparator.comparingInt(VideoFormat::height).reversed()
                        .thenComparing(Comparator.comparingDouble(VideoFormat::fps).reversed())
                        .thenComparing(Comparator.comparingDouble(VideoFormat::totalBitrateKbps).reversed()))
                .toList();
    }

    public List<VideoFormat> audioFormats() {
        return formats.stream()
                .filter(VideoFormat::isAudioOnly)
                .sorted(Comparator.comparingDouble(VideoFormat::totalBitrateKbps).reversed())
                .toList();
    }

    public List<Integer> availableHeights() {
        return formats.stream()
                .filter(VideoFormat::hasVideo)
                .map(VideoFormat::height)
                .filter(h -> h > 0)
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    public static String formatSeconds(long totalSeconds) {
        if (totalSeconds < 0) {
            return "--:--";
        }
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%d:%02d", minutes, seconds);
    }
}
