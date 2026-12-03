package com.unnatxlabs.ytd4j.infrastructure.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OsPlatformTest {

    @Test
    void classifiesOperatingSystemsCorrectly() {
        assertThat(OsPlatform.fromOsName("Windows 11")).isEqualTo(OsPlatform.WINDOWS);
        assertThat(OsPlatform.fromOsName("Mac OS X")).isEqualTo(OsPlatform.MACOS);
        assertThat(OsPlatform.fromOsName("Darwin")).isEqualTo(OsPlatform.MACOS);
        assertThat(OsPlatform.fromOsName("Linux")).isEqualTo(OsPlatform.LINUX);
        assertThat(OsPlatform.fromOsName(null)).isEqualTo(OsPlatform.LINUX);
    }

    @Test
    void formatsPlatformExecutableNames() {
        assertThat(OsPlatform.WINDOWS.executableName("yt-dlp")).isEqualTo("yt-dlp.exe");
        assertThat(OsPlatform.MACOS.executableName("yt-dlp")).isEqualTo("yt-dlp");
        assertThat(OsPlatform.LINUX.executableName("ffmpeg")).isEqualTo("ffmpeg");
    }
}
