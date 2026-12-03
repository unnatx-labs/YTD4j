package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Combined readiness status of both required external CLI binaries.
 */
public record BinariesStatus(BinaryInfo ytDlp, BinaryInfo ffmpeg) {

    public BinariesStatus {
        Objects.requireNonNull(ytDlp, "ytDlp must not be null");
        Objects.requireNonNull(ffmpeg, "ffmpeg must not be null");
    }

    public static BinariesStatus unknown() {
        return new BinariesStatus(
                BinaryInfo.missing(BinaryTool.YT_DLP),
                BinaryInfo.missing(BinaryTool.FFMPEG)
        );
    }

    public boolean allReady() {
        return ytDlp.isAvailable() && ffmpeg.isAvailable();
    }

    public BinaryInfo forTool(BinaryTool tool) {
        return switch (tool) {
            case YT_DLP -> ytDlp;
            case FFMPEG -> ffmpeg;
        };
    }
}
