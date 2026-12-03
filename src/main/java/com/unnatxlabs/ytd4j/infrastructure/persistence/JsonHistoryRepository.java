package com.unnatxlabs.ytd4j.infrastructure.persistence;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unnatxlabs.ytd4j.application.port.out.HistoryRepositoryPort;
import com.unnatxlabs.ytd4j.domain.exception.Ytd4jException;
import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;
import com.unnatxlabs.ytd4j.infrastructure.config.AppPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;

/**
 * Atomic JSON-backed repository storing completed download history entries.
 */
@Component
public final class JsonHistoryRepository implements HistoryRepositoryPort {

    private static final Logger log = LoggerFactory.getLogger(JsonHistoryRepository.class);
    private static final TypeReference<List<DownloadHistoryItem>> LIST_TYPE = new TypeReference<>() {};

    private final Path historyFile;
    private final ObjectMapper objectMapper;

    @Autowired
    public JsonHistoryRepository(AppPaths appPaths, ObjectMapper objectMapper) {
        this(Objects.requireNonNull(appPaths, "appPaths must not be null").historyFile(), objectMapper);
    }

    public JsonHistoryRepository(Path historyFile, ObjectMapper objectMapper) {
        this.historyFile = Objects.requireNonNull(historyFile, "historyFile must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    @Override
    public List<DownloadHistoryItem> loadAll() {
        if (!Files.exists(historyFile)) {
            return List.of();
        }
        try {
            List<DownloadHistoryItem> loaded = objectMapper.readValue(historyFile.toFile(), LIST_TYPE);
            return loaded == null ? List.of() : List.copyOf(loaded);
        } catch (IOException ex) {
            log.warn("Failed to read history file {}; backing up and starting fresh", historyFile, ex);
            backupCorruptFile();
            return List.of();
        }
    }

    @Override
    public void saveAll(List<DownloadHistoryItem> items) {
        Objects.requireNonNull(items, "items must not be null");
        try {
            Path parent = historyFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = historyFile.resolveSibling(historyFile.getFileName() + ".tmp");
            objectMapper.writeValue(tempFile.toFile(), items);
            try {
                Files.move(tempFile, historyFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, historyFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new Ytd4jException("Unable to persist download history to " + historyFile, ex);
        }
    }

    private void backupCorruptFile() {
        try {
            Path backup = historyFile.resolveSibling(historyFile.getFileName() + ".corrupt");
            Files.copy(historyFile, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }
}
