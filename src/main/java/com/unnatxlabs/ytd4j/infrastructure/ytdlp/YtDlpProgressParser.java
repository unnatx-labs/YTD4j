package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.unnatxlabs.ytd4j.domain.model.DownloadProgress;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Parses machine-readable yt-dlp --progress-template and --print output lines into DownloadProgress and Path.
 */
@Component
public final class YtDlpProgressParser {

    public static final String DOWNLOAD_PREFIX = "YTD4J_PROG|";
    public static final String POSTPROCESS_PREFIX = "YTD4J_POST|";
    public static final String FILEPATH_PREFIX = "YTD4J_FILE|";

    public static final String DOWNLOAD_TEMPLATE =
            "download:" + DOWNLOAD_PREFIX
                    + "%(progress.status)s|%(progress.downloaded_bytes)s|%(progress.total_bytes)s|"
                    + "%(progress.total_bytes_estimate)s|%(progress.speed)s|%(progress.eta)s";

    public static final String POSTPROCESS_TEMPLATE =
            "postprocess:" + POSTPROCESS_PREFIX + "%(progress.status)s|%(progress.postprocessor)s";

    public Optional<DownloadProgress> parseProgress(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }
        String trimmed = line.trim();
        if (trimmed.startsWith(DOWNLOAD_PREFIX)) {
            return parseDownloadLine(trimmed.substring(DOWNLOAD_PREFIX.length()));
        }
        if (trimmed.startsWith(POSTPROCESS_PREFIX)) {
            return parsePostProcessLine(trimmed.substring(POSTPROCESS_PREFIX.length()));
        }
        return Optional.empty();
    }

    public Optional<Path> parseOutputFile(String line) {
        if (line == null) {
            return Optional.empty();
        }
        String trimmed = line.trim();
        if (!trimmed.startsWith(FILEPATH_PREFIX)) {
            return Optional.empty();
        }
        String pathStr = trimmed.substring(FILEPATH_PREFIX.length()).trim();
        if (pathStr.isEmpty() || "NA".equalsIgnoreCase(pathStr)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Path.of(pathStr));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private Optional<DownloadProgress> parseDownloadLine(String payload) {
        String[] parts = payload.split("\\|", -1);
        if (parts.length < 6) {
            return Optional.empty();
        }
        String status = parts[0].trim();
        long downloaded = parseLong(parts[1], 0L);
        long total = parseLong(parts[2], -1L);
        if (total <= 0) {
            total = parseLong(parts[3], -1L);
        }
        double speed = parseDouble(parts[4], -1.0);
        long eta = parseLong(parts[5], -1L);

        double percent;
        if ("finished".equalsIgnoreCase(status)) {
            percent = 100.0;
        } else if (total > 0) {
            percent = Math.min(100.0, (downloaded * 100.0) / total);
        } else {
            percent = -1.0;
        }

        String stage = "finished".equalsIgnoreCase(status)
                ? "Finalizing stream..."
                : "Downloading...";

        return Optional.of(new DownloadProgress(percent, downloaded, total, speed, eta, false, stage));
    }

    private Optional<DownloadProgress> parsePostProcessLine(String payload) {
        String[] parts = payload.split("\\|", -1);
        String postProcessor = parts.length >= 2 ? parts[1].trim() : "";
        String stage = (postProcessor.isEmpty() || "NA".equalsIgnoreCase(postProcessor))
                ? "Post-processing with ffmpeg..."
                : "Post-processing (" + postProcessor + ")...";
        return Optional.of(DownloadProgress.postProcessing(stage));
    }

    private static long parseLong(String raw, long fallback) {
        if (raw == null) {
            return fallback;
        }
        String s = raw.trim();
        if (s.isEmpty() || "NA".equalsIgnoreCase(s) || "None".equalsIgnoreCase(s)) {
            return fallback;
        }
        try {
            return Math.round(Double.parseDouble(s));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static double parseDouble(String raw, double fallback) {
        if (raw == null) {
            return fallback;
        }
        String s = raw.trim();
        if (s.isEmpty() || "NA".equalsIgnoreCase(s) || "None".equalsIgnoreCase(s)) {
            return fallback;
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
