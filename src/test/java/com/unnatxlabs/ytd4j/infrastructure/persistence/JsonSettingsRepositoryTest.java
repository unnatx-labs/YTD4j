package com.unnatxlabs.ytd4j.infrastructure.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class JsonSettingsRepositoryTest {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT);

    @Test
    void returnsDefaultsWhenFileDoesNotExist(@TempDir Path tempDir) {
        Path settingsFile = tempDir.resolve("config/settings.json");
        Path defaultDownloadDir = tempDir.resolve("Downloads/YTD4j");
        JsonSettingsRepository repo = new JsonSettingsRepository(settingsFile, defaultDownloadDir, objectMapper);

        AppSettings loaded = repo.load();

        assertThat(loaded.downloadDirectory()).isEqualTo(defaultDownloadDir.toString());
        assertThat(loaded.theme()).isEqualTo(AppTheme.DARK);
        assertThat(loaded.maxConcurrentDownloads()).isEqualTo(2);
        assertThat(loaded.downloadSubtitles()).isFalse();
        assertThat(loaded.subtitleLanguages()).isEqualTo("en.*");
        assertThat(loaded.rateLimit()).isEmpty();
    }

    @Test
    void persistsAndReloadsSettingsAtomically(@TempDir Path tempDir) {
        Path settingsFile = tempDir.resolve("config/settings.json");
        Path defaultDownloadDir = tempDir.resolve("Downloads/YTD4j");
        JsonSettingsRepository repo = new JsonSettingsRepository(settingsFile, defaultDownloadDir, objectMapper);

        AppSettings custom = new AppSettings(
                tempDir.resolve("MyVideos").toString(),
                AppTheme.LIGHT,
                4,
                "%(uploader)s - %(title)s.%(ext)s",
                false,
                true,
                "/usr/local/bin/yt-dlp",
                "/usr/local/bin/ffmpeg",
                true,
                "en.*,hi.*",
                "5M"
        );

        repo.save(custom);
        AppSettings reloaded = repo.load();

        assertThat(reloaded).isEqualTo(custom);
        assertThat(Files.exists(settingsFile.resolveSibling("settings.json.tmp"))).isFalse();
    }

    @Test
    void recoversGracefullyAndBacksUpCorruptSettingsFile(@TempDir Path tempDir) throws Exception {
        Path settingsFile = tempDir.resolve("settings.json");
        Path defaultDownloadDir = tempDir.resolve("Downloads/YTD4j");
        Files.writeString(settingsFile, "{ not valid json !!!");

        JsonSettingsRepository repo = new JsonSettingsRepository(settingsFile, defaultDownloadDir, objectMapper);
        AppSettings loaded = repo.load();

        assertThat(loaded.downloadDirectory()).isEqualTo(defaultDownloadDir.toString());
        assertThat(Files.exists(tempDir.resolve("settings.json.corrupt"))).isTrue();
    }
}
