package com.unnatxlabs.ytd4j.domain.model;

/**
 * External CLI engines managed or resolved by YTD4j.
 */
public enum BinaryTool {
    YT_DLP("yt-dlp", "YouTube & media extractor"),
    FFMPEG("ffmpeg", "Audio/video muxer & converter");

    private final String executableBaseName;
    private final String description;

    BinaryTool(String executableBaseName, String description) {
        this.executableBaseName = executableBaseName;
        this.description = description;
    }

    public String executableBaseName() {
        return executableBaseName;
    }

    public String description() {
        return description;
    }
}
