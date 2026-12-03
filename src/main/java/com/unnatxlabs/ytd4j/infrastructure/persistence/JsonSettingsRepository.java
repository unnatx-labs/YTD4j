package com.unnatxlabs.ytd4j.infrastructure.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unnatxlabs.ytd4j.application.port.out.SettingsRepositoryPort;
import com.unnatxlabs.ytd4j.domain.exception.Ytd4jException;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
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
import java.util.Objects;

/**
 * JSON-backed settings repository using atomic file replacement to prevent corruption on crashes.
 */
@Component
public final class JsonSettingsRepository implements SettingsRepositoryPort {

    private static final Logger log = LoggerFactory.getLogger(JsonSettingsRepository.class);

    private final Path settingsFile;
    private final Path defaultDownloadDir;
    private final ObjectMapper objectMapper;

    @Autowired
    public JsonSettingsRepository(AppPaths appPaths, ObjectMapper objectMapper) {
        this(
                Objects.requireNonNull(appPaths, "appPaths must not be null").settingsFile(),
                appPaths.defaultDownloadDir(),
                objectMapper
        );
    }

    public JsonSettingsRepository(Path settingsFile, Path defaultDownloadDir, ObjectMapper objectMapper) {
        this.settingsFile = Objects.requireNonNull(settingsFile, "settingsFile must not be null");
        this.defaultDownloadDir = Objects.requireNonNull(defaultDownloadDir, "defaultDownloadDir must not be null");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    @Override
    public AppSettings load() {
        AppSettings defaults = AppSettings.defaults(defaultDownloadDir.toString());
        if (!Files.exists(settingsFile)) {
            log.info("Settings file not found at {}; using defaults", settingsFile);
            return defaults;
        }
        try {
            AppSettings loaded = objectMapper.readValue(settingsFile.toFile(), AppSettings.class);
            if (loaded == null) {
                return defaults;
            }
            if (loaded.downloadDirectory().isBlank()) {
                return loaded.withDownloadDirectory(defaultDownloadDir.toString());
            }
            return loaded;
        } catch (IOException ex) {
            log.warn("Failed to parse settings file {}; backing up and falling back to defaults", settingsFile, ex);
            backupCorruptFile();
            return defaults;
        }
    }

    @Override
    public void save(AppSettings settings) {
        Objects.requireNonNull(settings, "settings must not be null");
        try {
            Path parent = settingsFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = settingsFile.resolveSibling(settingsFile.getFileName() + ".tmp");
            objectMapper.writeValue(tempFile.toFile(), settings);
            try {
                Files.move(tempFile, settingsFile, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, settingsFile, StandardCopyOption.REPLACE_EXISTING);
            }
            log.debug("Persisted settings to {}", settingsFile);
        } catch (IOException ex) {
            throw new Ytd4jException("Unable to save settings to " + settingsFile, ex);
        }
    }

    private void backupCorruptFile() {
        try {
            Path backup = settingsFile.resolveSibling(settingsFile.getFileName() + ".corrupt");
            Files.copy(settingsFile, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.debug("Unable to back up corrupt settings file", ex);
        }
    }
}
