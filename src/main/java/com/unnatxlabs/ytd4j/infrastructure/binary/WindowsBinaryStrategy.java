package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.infrastructure.config.OsPlatform;
import org.springframework.stereotype.Component;

import java.net.URI;

/**
 * Windows binary download strategy (yt-dlp.exe + BtbN static ffmpeg build ZIP).
 */
@Component
public final class WindowsBinaryStrategy implements BinaryDownloadStrategy {

    private static final URI YT_DLP_WIN64 =
            URI.create("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp.exe");
    private static final URI FFMPEG_WIN64 =
            URI.create("https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-win64-gpl.zip");

    @Override
    public boolean supports(OsPlatform platform) {
        return platform == OsPlatform.WINDOWS;
    }

    @Override
    public URI ytDlpDownloadUri(String arch) {
        return YT_DLP_WIN64;
    }

    @Override
    public URI ffmpegDownloadUri(String arch) {
        return FFMPEG_WIN64;
    }

    @Override
    public ArchiveFormat ffmpegArchiveFormat() {
        return ArchiveFormat.ZIP;
    }
}
