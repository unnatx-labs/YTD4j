package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.infrastructure.config.OsPlatform;
import org.springframework.stereotype.Component;

import java.net.URI;

/**
 * Linux binary download strategy supporting both amd64 and arm64 architectures.
 */
@Component
public final class LinuxBinaryStrategy implements BinaryDownloadStrategy {

    private static final URI YT_DLP_AMD64 =
            URI.create("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_linux");
    private static final URI YT_DLP_ARM64 =
            URI.create("https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp_linux_aarch64");

    private static final URI FFMPEG_AMD64 =
            URI.create("https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-linux64-gpl.tar.xz");
    private static final URI FFMPEG_ARM64 =
            URI.create("https://github.com/BtbN/FFmpeg-Builds/releases/download/latest/ffmpeg-master-latest-linuxarm64-gpl.tar.xz");

    @Override
    public boolean supports(OsPlatform platform) {
        return platform == OsPlatform.LINUX;
    }

    @Override
    public URI ytDlpDownloadUri(String arch) {
        return "arm64".equalsIgnoreCase(arch) ? YT_DLP_ARM64 : YT_DLP_AMD64;
    }

    @Override
    public URI ffmpegDownloadUri(String arch) {
        return "arm64".equalsIgnoreCase(arch) ? FFMPEG_ARM64 : FFMPEG_AMD64;
    }

    @Override
    public ArchiveFormat ffmpegArchiveFormat() {
        return ArchiveFormat.TAR_XZ;
    }
}
