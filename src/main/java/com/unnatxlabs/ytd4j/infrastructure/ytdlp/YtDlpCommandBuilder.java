package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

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
            args.add("--newline");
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
