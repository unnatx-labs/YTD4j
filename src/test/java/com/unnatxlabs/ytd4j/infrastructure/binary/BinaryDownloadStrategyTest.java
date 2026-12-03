package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import com.unnatxlabs.ytd4j.infrastructure.config.OsPlatform;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BinaryDownloadStrategyTest {

    @Test
    void selectsCorrectPlatformStrategiesAndUrls() {
        WindowsBinaryStrategy win = new WindowsBinaryStrategy();
        MacOsBinaryStrategy mac = new MacOsBinaryStrategy();
        LinuxBinaryStrategy linux = new LinuxBinaryStrategy();

        assertThat(win.supports(OsPlatform.WINDOWS)).isTrue();
        assertThat(win.ytDlpDownloadUri("amd64").toString()).endsWith("/yt-dlp.exe");
        assertThat(win.ffmpegArchiveFormat()).isEqualTo(BinaryDownloadStrategy.ArchiveFormat.ZIP);

        assertThat(mac.supports(OsPlatform.MACOS)).isTrue();
        assertThat(mac.ytDlpDownloadUri("arm64").toString()).endsWith("/yt-dlp_macos");
        assertThat(mac.ffmpegArchiveFormat()).isEqualTo(BinaryDownloadStrategy.ArchiveFormat.ZIP);

        assertThat(linux.supports(OsPlatform.LINUX)).isTrue();
        assertThat(linux.ytDlpDownloadUri("amd64").toString()).endsWith("/yt-dlp_linux");
        assertThat(linux.ytDlpDownloadUri("arm64").toString()).endsWith("/yt-dlp_linux_aarch64");
        assertThat(linux.ffmpegDownloadUri("arm64").toString()).contains("linuxarm64");
        assertThat(linux.ffmpegArchiveFormat()).isEqualTo(BinaryDownloadStrategy.ArchiveFormat.TAR_XZ);
    }

    @Test
    void parsesYtDlpAndFfmpegVersionOutputs() {
        assertThat(ManagedBinaryAdapter.parseVersion(BinaryTool.YT_DLP, "2026.11.18\n"))
                .isEqualTo("2026.11.18");

        String ffmpegBanner = """
                ffmpeg version N-117890-g1234abcd Copyright (c) 2000-2026 the FFmpeg developers
                built with gcc 14.2.0
                """;
        assertThat(ManagedBinaryAdapter.parseVersion(BinaryTool.FFMPEG, ffmpegBanner))
                .isEqualTo("N-117890-g1234abcd");
    }
}
