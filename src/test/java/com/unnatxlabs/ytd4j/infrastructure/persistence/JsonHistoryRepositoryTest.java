package com.unnatxlabs.ytd4j.infrastructure.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JsonHistoryRepositoryTest {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .enable(SerializationFeature.INDENT_OUTPUT);

    @Test
    void returnsEmptyListWhenFileDoesNotExist(@TempDir Path tempDir) {
        JsonHistoryRepository repo = new JsonHistoryRepository(tempDir.resolve("history.json"), objectMapper);
        assertThat(repo.loadAll()).isEmpty();
    }

    @Test
    void persistsAndReloadsHistoryAtomically(@TempDir Path tempDir) {
        Path historyFile = tempDir.resolve("data/history.json");
        JsonHistoryRepository repo = new JsonHistoryRepository(historyFile, objectMapper);

        List<DownloadHistoryItem> items = List.of(
                new DownloadHistoryItem(
                        "h1",
                        "Clean Architecture Talk",
                        "https://youtu.be/clean",
                        "1080p (Full HD)",
                        tempDir.resolve("clean.mp4").toString(),
                        42_500_000L,
                        Instant.parse("2026-12-03T10:15:30Z")
                ),
                new DownloadHistoryItem(
                        "h2",
                        "Lo-Fi Mix",
                        "https://youtu.be/lofi",
                        "Audio Only (MP3)",
                        tempDir.resolve("lofi.mp3").toString(),
                        8_120_000L,
                        Instant.parse("2026-12-03T09:00:00Z")
                )
        );

        repo.saveAll(items);
        List<DownloadHistoryItem> reloaded = repo.loadAll();

        assertThat(reloaded).containsExactlyElementsOf(items);
        assertThat(Files.exists(historyFile.resolveSibling("history.json.tmp"))).isFalse();
    }

    @Test
    void recoversGracefullyAndBacksUpCorruptHistoryFile(@TempDir Path tempDir) throws Exception {
        Path historyFile = tempDir.resolve("history.json");
        Files.writeString(historyFile, "[ corrupt json payload !!!");

        JsonHistoryRepository repo = new JsonHistoryRepository(historyFile, objectMapper);
        assertThat(repo.loadAll()).isEmpty();
        assertThat(Files.exists(tempDir.resolve("history.json.corrupt"))).isTrue();
    }
}
