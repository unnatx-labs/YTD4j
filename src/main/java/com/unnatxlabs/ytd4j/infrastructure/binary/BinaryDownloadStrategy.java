package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.infrastructure.config.OsPlatform;

import java.net.URI;

/**
 * Strategy encapsulating OS- and architecture-specific download URLs and archive formats for yt-dlp and ffmpeg.
 */
public interface BinaryDownloadStrategy {

    enum ArchiveFormat {
        RAW,
        ZIP,
        TAR_XZ
    }

    boolean supports(OsPlatform platform);

    URI ytDlpDownloadUri(String arch);

    URI ffmpegDownloadUri(String arch);

    ArchiveFormat ffmpegArchiveFormat();
}
