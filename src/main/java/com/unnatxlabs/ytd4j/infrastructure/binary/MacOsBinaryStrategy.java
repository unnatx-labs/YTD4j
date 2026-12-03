package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.infrastructure.config.OsPlatform;
import org.springframework.stereotype.Component;

import java.net.URI;

/**
 * macOS binary download strategy (universal yt-dlp_macos + Evermeet static ffmpeg ZIP).
 */
@Component
public final class MacOsBinaryStrategy implements BinaryDownloadStrategy {

    private static final URI YT_DLP_MACOS =
            URI.create("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_macos");
    private static final URI FFMPEG_MACOS =
            URI.create("https://evermeet.cx/ffmpeg/getrelease/zip");

    @Override
    public boolean supports(OsPlatform platform) {
        return platform == OsPlatform.MACOS;
    }

    @Override
    public URI ytDlpDownloadUri(String arch) {
        return YT_DLP_MACOS;
    }

    @Override
    public URI ffmpegDownloadUri(String arch) {
        return FFMPEG_MACOS;
    }

    @Override
    public ArchiveFormat ffmpegArchiveFormat() {
        return ArchiveFormat.ZIP;
    }
}
