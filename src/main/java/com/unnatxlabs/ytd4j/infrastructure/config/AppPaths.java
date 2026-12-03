package com.unnatxlabs.ytd4j.infrastructure.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Resolves OS-standard application directories for data, binaries, configuration, logs, and downloads.
 */
public final class AppPaths {

    private static final String APP_DIR_NAME = "YTD4j";
    private static final String LINUX_APP_DIR_NAME = "ytd4j";

    private final Path dataDir;
    private final Path binDir;
    private final Path configDir;
    private final Path logsDir;
    private final Path defaultDownloadDir;

    private AppPaths(Path dataDir, Path binDir, Path configDir, Path logsDir, Path defaultDownloadDir) {
        this.dataDir = Objects.requireNonNull(dataDir);
        this.binDir = Objects.requireNonNull(binDir);
        this.configDir = Objects.requireNonNull(configDir);
        this.logsDir = Objects.requireNonNull(logsDir);
        this.defaultDownloadDir = Objects.requireNonNull(defaultDownloadDir);
    }

    public static AppPaths detect() {
        return resolve(
                OsPlatform.detect(),
                Path.of(System.getProperty("user.home")),
                System::getenv
        );
    }

    public static AppPaths resolve(OsPlatform platform, Path userHome, UnaryOperator<String> envLookup) {
        Objects.requireNonNull(platform, "platform must not be null");
        Objects.requireNonNull(userHome, "userHome must not be null");
        Objects.requireNonNull(envLookup, "envLookup must not be null");

        Path defaultDownloads = userHome.resolve("Downloads").resolve(APP_DIR_NAME);

        return switch (platform) {
            case WINDOWS -> {
                String localAppData = envLookup.apply("LOCALAPPDATA");
                Path base = (localAppData != null && !localAppData.isBlank())
                        ? Path.of(localAppData).resolve(APP_DIR_NAME)
                        : userHome.resolve("AppData").resolve("Local").resolve(APP_DIR_NAME);
                yield new AppPaths(
                        base,
                        base.resolve("bin"),
                        base.resolve("config"),
                        base.resolve("logs"),
                        defaultDownloads
                );
            }
            case MACOS -> {
                Path base = userHome.resolve("Library").resolve("Application Support").resolve(APP_DIR_NAME);
                Path logs = userHome.resolve("Library").resolve("Logs").resolve(APP_DIR_NAME);
                yield new AppPaths(
                        base,
                        base.resolve("bin"),
                        base.resolve("config"),
                        logs,
                        defaultDownloads
                );
            }
            case LINUX -> {
                Path xdgData = resolveXdg(envLookup, "XDG_DATA_HOME", userHome.resolve(".local").resolve("share"));
                Path xdgConfig = resolveXdg(envLookup, "XDG_CONFIG_HOME", userHome.resolve(".config"));
                Path xdgState = resolveXdg(envLookup, "XDG_STATE_HOME", userHome.resolve(".local").resolve("state"));

                Path data = xdgData.resolve(LINUX_APP_DIR_NAME);
                Path config = xdgConfig.resolve(LINUX_APP_DIR_NAME);
                Path logs = xdgState.resolve(LINUX_APP_DIR_NAME).resolve("logs");
                yield new AppPaths(
                        data,
                        data.resolve("bin"),
                        config,
                        logs,
                        defaultDownloads
                );
            }
        };
    }

    private static Path resolveXdg(UnaryOperator<String> envLookup, String variable, Path fallback) {
        String value = envLookup.apply(variable);
        return (value != null && !value.isBlank()) ? Path.of(value) : fallback;
    }

    public void ensureDirectoriesExist() throws IOException {
        Files.createDirectories(dataDir);
        Files.createDirectories(binDir);
        Files.createDirectories(configDir);
        Files.createDirectories(logsDir);
    }

    public Path dataDir() {
        return dataDir;
    }

    public Path binDir() {
        return binDir;
    }

    public Path configDir() {
        return configDir;
    }

    public Path logsDir() {
        return logsDir;
    }

    public Path defaultDownloadDir() {
        return defaultDownloadDir;
    }

    public Path settingsFile() {
        return configDir.resolve("settings.json");
    }

    public Path historyFile() {
        return dataDir.resolve("history.json");
    }
}
