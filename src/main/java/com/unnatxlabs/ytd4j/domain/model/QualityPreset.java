package com.unnatxlabs.ytd4j.domain.model;

/**
 * User-friendly download quality presets mapped to yt-dlp format selector expressions.
 */
public enum QualityPreset {
    BEST_VIDEO("Best Available (Video + Audio)", "bestvideo+bestaudio/best", false, ""),
    UHD_2160P("4K Ultra HD (up to 2160p)", "bestvideo[height<=2160]+bestaudio/best[height<=2160]", false, ""),
    QHD_1440P("2K QHD (up to 1440p)", "bestvideo[height<=1440]+bestaudio/best[height<=1440]", false, ""),
    FHD_1080P("Full HD (up to 1080p)", "bestvideo[height<=1080]+bestaudio/best[height<=1080]", false, ""),
    HD_720P("HD (up to 720p)", "bestvideo[height<=720]+bestaudio/best[height<=720]", false, ""),
    SD_480P("SD (up to 480p)", "bestvideo[height<=480]+bestaudio/best[height<=480]", false, ""),
    AUDIO_MP3("Audio Only — MP3 (Best)", "bestaudio/best", true, "mp3"),
    AUDIO_M4A("Audio Only — M4A (Best)", "bestaudio/best", true, "m4a"),
    AUDIO_OPUS("Audio Only — Opus (Best)", "bestaudio/best", true, "opus");

    private final String displayName;
    private final String ytDlpFormatSelector;
    private final boolean audioOnly;
    private final String audioFormat;

    QualityPreset(String displayName, String ytDlpFormatSelector, boolean audioOnly, String audioFormat) {
        this.displayName = displayName;
        this.ytDlpFormatSelector = ytDlpFormatSelector;
        this.audioOnly = audioOnly;
        this.audioFormat = audioFormat;
    }

    public String displayName() {
        return displayName;
    }

    public String ytDlpFormatSelector() {
        return ytDlpFormatSelector;
    }

    public boolean isAudioOnly() {
        return audioOnly;
    }

    public String audioFormat() {
        return audioFormat;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
