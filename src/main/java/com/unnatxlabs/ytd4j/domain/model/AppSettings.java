package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Immutable user configuration settings for YTD4j.
 */
public record AppSettings(
        String downloadDirectory,
        AppTheme theme,
        int maxConcurrentDownloads,
        String filenameTemplate,
        boolean embedMetadata,
        boolean embedThumbnail,
        String customYtDlpPath,
        String customFfmpegPath,
        boolean downloadSubtitles,
        String subtitleLanguages,
        String rateLimit
) {
    public static final int MIN_CONCURRENT_DOWNLOADS = 1;
    public static final int MAX_CONCURRENT_DOWNLOADS = 6;
    public static final String DEFAULT_FILENAME_TEMPLATE = "%(title)s [%(id)s].%(ext)s";
    public static final String DEFAULT_SUBTITLE_LANGUAGES = "en.*";

    public AppSettings {
        downloadDirectory = (downloadDirectory == null || downloadDirectory.isBlank()) ? "" : downloadDirectory.trim();
        theme = Objects.requireNonNullElse(theme, AppTheme.DARK);
        maxConcurrentDownloads = Math.clamp(maxConcurrentDownloads, MIN_CONCURRENT_DOWNLOADS, MAX_CONCURRENT_DOWNLOADS);
        filenameTemplate = (filenameTemplate == null || filenameTemplate.isBlank())
                ? DEFAULT_FILENAME_TEMPLATE
                : filenameTemplate.trim();
        customYtDlpPath = normalizeOptional(customYtDlpPath);
        customFfmpegPath = normalizeOptional(customFfmpegPath);
        subtitleLanguages = (subtitleLanguages == null || subtitleLanguages.isBlank())
                ? DEFAULT_SUBTITLE_LANGUAGES
                : subtitleLanguages.trim();
        rateLimit = normalizeOptional(rateLimit);
    }

    public static AppSettings defaults(String defaultDownloadDir) {
        return new AppSettings(
                defaultDownloadDir,
                AppTheme.DARK,
                2,
                DEFAULT_FILENAME_TEMPLATE,
                true,
                true,
                "",
                "",
                false,
                DEFAULT_SUBTITLE_LANGUAGES,
                ""
        );
    }

    public AppSettings withTheme(AppTheme newTheme) {
        return new AppSettings(
                downloadDirectory,
                newTheme,
                maxConcurrentDownloads,
                filenameTemplate,
                embedMetadata,
                embedThumbnail,
                customYtDlpPath,
                customFfmpegPath,
                downloadSubtitles,
                subtitleLanguages,
                rateLimit
        );
    }

    public AppSettings withDownloadDirectory(String newDir) {
        return new AppSettings(
                newDir,
                theme,
                maxConcurrentDownloads,
                filenameTemplate,
                embedMetadata,
                embedThumbnail,
                customYtDlpPath,
                customFfmpegPath,
                downloadSubtitles,
                subtitleLanguages,
                rateLimit
        );
    }

    private static String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? "" : value.trim();
    }
}
