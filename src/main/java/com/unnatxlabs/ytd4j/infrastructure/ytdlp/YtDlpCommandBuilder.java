package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.QualityPreset;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Type-safe Builder constructing OS-safe yt-dlp CLI argument lists without invoking a system shell.
 */
public final class YtDlpCommandBuilder {

    private final List<String> args = new ArrayList<>();
    private String targetUrl;

    private YtDlpCommandBuilder(Path ytDlpExecutable) {
        Objects.requireNonNull(ytDlpExecutable, "ytDlpExecutable must not be null");
        args.add(ytDlpExecutable.toString());
        args.add("--no-warnings");
        args.add("--encoding");
        args.add("utf-8");
    }

    public static YtDlpCommandBuilder create(Path ytDlpExecutable) {
        return new YtDlpCommandBuilder(ytDlpExecutable);
    }

    public static List<String> buildProbeCommand(Path ytDlpExecutable, String url, boolean ignorePlaylist) {
        YtDlpCommandBuilder builder = create(ytDlpExecutable)
                .dumpSingleJson()
                .skipDownload();
        if (ignorePlaylist) {
            builder.noPlaylist();
        } else {
            builder.flatPlaylist();
        }
        return builder.url(url).build();
    }

    public static List<String> buildDownloadCommand(
            DownloadSelection selection,
            AppSettings settings,
            BinariesStatus binaries
    ) {
        Objects.requireNonNull(selection, "selection must not be null");
        Objects.requireNonNull(settings, "settings must not be null");
        Objects.requireNonNull(binaries, "binaries must not be null");

        YtDlpCommandBuilder builder = create(binaries.ytDlp().executablePath())
                .noPlaylist()
                .noSimulate()
                .progress()
                .newline()
                .progressTemplate(YtDlpProgressParser.DOWNLOAD_TEMPLATE)
                .progressTemplate(YtDlpProgressParser.POSTPROCESS_TEMPLATE)
                .printAfterMoveFilepath(YtDlpProgressParser.FILEPATH_PREFIX)
                .outputTemplate(selection.outputDirectory(), settings.filenameTemplate())
                .embedMetadata(settings.embedMetadata());

        if (binaries.ffmpeg().isAvailable()) {
            builder.ffmpegLocation(binaries.ffmpeg().executablePath());
        }

        builder.rateLimit(settings.rateLimit());

        QualityPreset preset = selection.preset();
        if (selection.usesCustomFormat()) {
            builder.format(selection.customFormatId());
            if (!selection.outputContainer().isBlank()) {
                builder.mergeOutputFormat(selection.outputContainer());
            }
            builder.embedThumbnail(settings.embedThumbnail());
            builder.subtitles(settings.downloadSubtitles(), settings.subtitleLanguages());
        } else if (preset.isAudioOnly()) {
            builder.format(preset.ytDlpFormatSelector())
                    .extractAudio(preset.audioFormat())
                    .embedThumbnail(settings.embedThumbnail());
        } else {
            builder.format(preset.ytDlpFormatSelector());
            if (!selection.outputContainer().isBlank()) {
                builder.mergeOutputFormat(selection.outputContainer());
            }
            builder.embedThumbnail(settings.embedThumbnail());
            builder.subtitles(settings.downloadSubtitles(), settings.subtitleLanguages());
        }

        return builder.url(selection.url()).build();
    }

    public YtDlpCommandBuilder dumpSingleJson() {
        args.add("--dump-single-json");
        return this;
    }

    public YtDlpCommandBuilder flatPlaylist() {
        args.add("--flat-playlist");
        return this;
    }

    public YtDlpCommandBuilder noPlaylist() {
        args.add("--no-playlist");
        return this;
    }

    public YtDlpCommandBuilder skipDownload() {
        args.add("--skip-download");
        return this;
    }

    public YtDlpCommandBuilder noSimulate() {
        args.add("--no-simulate");
        return this;
    }

    public YtDlpCommandBuilder progress() {
        args.add("--progress");
        return this;
    }

    public YtDlpCommandBuilder newline() {
        args.add("--newline");
        return this;
    }

    public YtDlpCommandBuilder ffmpegLocation(Path ffmpegExecutable) {
        if (ffmpegExecutable != null) {
            args.add("--ffmpeg-location");
            Path parent = ffmpegExecutable.getParent();
            args.add(parent != null ? parent.toString() : ffmpegExecutable.toString());
        }
        return this;
    }

    public YtDlpCommandBuilder format(String formatSelector) {
        if (formatSelector != null && !formatSelector.isBlank()) {
            args.add("-f");
            args.add(formatSelector);
        }
        return this;
    }

    public YtDlpCommandBuilder mergeOutputFormat(String container) {
        if (container != null && !container.isBlank()) {
            args.add("--merge-output-format");
            args.add(container);
        }
        return this;
    }

    public YtDlpCommandBuilder extractAudio(String audioFormat) {
        args.add("-x");
        if (audioFormat != null && !audioFormat.isBlank()) {
            args.add("--audio-format");
            args.add(audioFormat);
            args.add("--audio-quality");
            args.add("0");
        }
        return this;
    }

    public YtDlpCommandBuilder outputTemplate(Path outputDir, String filenameTemplate) {
        Objects.requireNonNull(outputDir, "outputDir must not be null");
        args.add("-P");
        args.add(outputDir.toString());
        if (filenameTemplate != null && !filenameTemplate.isBlank()) {
            args.add("-o");
            args.add(filenameTemplate);
        }
        return this;
    }

    public YtDlpCommandBuilder embedMetadata(boolean enabled) {
        if (enabled) {
            args.add("--embed-metadata");
        }
        return this;
    }

    public YtDlpCommandBuilder embedThumbnail(boolean enabled) {
        if (enabled) {
            args.add("--embed-thumbnail");
        }
        return this;
    }

    public YtDlpCommandBuilder progressTemplate(String template) {
        if (template != null && !template.isBlank()) {
            args.add("--progress-template");
            args.add(template);
        }
        return this;
    }

    public YtDlpCommandBuilder printAfterMoveFilepath(String prefix) {
        args.add("--print");
        args.add("after_move:" + prefix + "%(filepath)s");
        return this;
    }

    public YtDlpCommandBuilder subtitles(boolean enabled, String languages) {
        if (enabled) {
            args.add("--write-subs");
            args.add("--write-auto-subs");
            args.add("--sub-langs");
            args.add((languages == null || languages.isBlank()) ? "en.*" : languages.trim());
            args.add("--embed-subs");
        }
        return this;
    }

    public YtDlpCommandBuilder rateLimit(String limit) {
        if (limit != null && !limit.isBlank()) {
            args.add("--limit-rate");
            args.add(limit.trim());
        }
        return this;
    }

    public YtDlpCommandBuilder url(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("url must not be blank");
        }
        this.targetUrl = url.trim();
        return this;
    }

    public List<String> build() {
        if (targetUrl == null || targetUrl.isBlank()) {
            throw new IllegalStateException("target URL must be specified before building command");
        }
        List<String> finalArgs = new ArrayList<>(args.size() + 2);
        finalArgs.addAll(args);
        // End-of-options marker prevents URLs starting with '-' from being parsed as CLI flags
        finalArgs.add("--");
        finalArgs.add(targetUrl);
        return List.copyOf(finalArgs);
    }
}
