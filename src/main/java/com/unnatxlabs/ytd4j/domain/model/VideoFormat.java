package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Represents a single downloadable stream format reported by yt-dlp.
 */
public record VideoFormat(
        String formatId,
        String extension,
        int width,
        int height,
        double fps,
        String videoCodec,
        String audioCodec,
        long filesizeBytes,
        double totalBitrateKbps,
        String formatNote
) {
    public VideoFormat {
        Objects.requireNonNull(formatId, "formatId must not be null");
        extension = Objects.requireNonNullElse(extension, "").trim();
        videoCodec = normalizeCodec(videoCodec);
        audioCodec = normalizeCodec(audioCodec);
        formatNote = Objects.requireNonNullElse(formatNote, "").trim();
    }

    public boolean hasVideo() {
        return !videoCodec.isEmpty() && !"none".equalsIgnoreCase(videoCodec);
    }

    public boolean hasAudio() {
        return !audioCodec.isEmpty() && !"none".equalsIgnoreCase(audioCodec);
    }

    public boolean isVideoOnly() {
        return hasVideo() && !hasAudio();
    }

    public boolean isAudioOnly() {
        return hasAudio() && !hasVideo();
    }

    public boolean isProgressive() {
        return hasVideo() && hasAudio();
    }

    public String resolutionLabel() {
        if (height > 0) {
            return height + "p" + (fps >= 48.0 ? Math.round(fps) : "");
        }
        if (isAudioOnly()) {
            return "Audio";
        }
        return formatNote.isBlank() ? "Unknown" : formatNote;
    }

    public String formattedSize() {
        if (filesizeBytes <= 0) {
            return "~unknown";
        }
        if (filesizeBytes < 1024 * 1024) {
            return String.format("%.0f KB", filesizeBytes / 1024.0);
        }
        double mb = filesizeBytes / (1024.0 * 1024.0);
        if (mb < 1024.0) {
            return String.format("%.1f MB", mb);
        }
        return String.format("%.2f GB", mb / 1024.0);
    }

    public String displayLabel() {
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(formatId).append("] ");
        if (hasVideo()) {
            sb.append(resolutionLabel());
            if (isVideoOnly()) {
                sb.append(" (video+auto audio)");
            }
        } else {
            sb.append("Audio");
            if (totalBitrateKbps > 0) {
                sb.append(" ").append(Math.round(totalBitrateKbps)).append(" kbps");
            }
        }
        if (!extension.isBlank()) {
            sb.append(" · ").append(extension.toUpperCase());
        }
        if (hasVideo() && !videoCodec.isBlank()) {
            sb.append(" · ").append(shortCodec(videoCodec));
        } else if (hasAudio() && !audioCodec.isBlank()) {
            sb.append(" · ").append(shortCodec(audioCodec));
        }
        if (filesizeBytes > 0) {
            sb.append(" · ").append(formattedSize());
        }
        return sb.toString();
    }

    private static String normalizeCodec(String codec) {
        if (codec == null || codec.isBlank() || "none".equalsIgnoreCase(codec.trim())) {
            return "";
        }
        return codec.trim();
    }

    private static String shortCodec(String codec) {
        int dot = codec.indexOf('.');
        return dot > 0 ? codec.substring(0, dot) : codec;
    }
}
