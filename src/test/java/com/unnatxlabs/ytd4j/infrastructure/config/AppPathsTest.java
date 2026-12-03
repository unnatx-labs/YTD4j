package com.unnatxlabs.ytd4j.infrastructure.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AppPathsTest {

    @Test
    void resolvesWindowsPathsUsingLocalAppData() {
        Path home = Path.of("C:/Users/alice");
        Map<String, String> env = Map.of("LOCALAPPDATA", "C:/Users/alice/AppData/Local");

        AppPaths paths = AppPaths.resolve(OsPlatform.WINDOWS, home, env::get);

        assertThat(paths.dataDir()).isEqualTo(Path.of("C:/Users/alice/AppData/Local/YTD4j"));
        assertThat(paths.binDir()).isEqualTo(Path.of("C:/Users/alice/AppData/Local/YTD4j/bin"));
        assertThat(paths.configDir()).isEqualTo(Path.of("C:/Users/alice/AppData/Local/YTD4j/config"));
        assertThat(paths.logsDir()).isEqualTo(Path.of("C:/Users/alice/AppData/Local/YTD4j/logs"));
        assertThat(paths.defaultDownloadDir()).isEqualTo(Path.of("C:/Users/alice/Downloads/YTD4j"));
    }

    @Test
    void resolvesMacOsStandardLibraryPaths() {
        Path home = Path.of("/Users/alice");

        AppPaths paths = AppPaths.resolve(OsPlatform.MACOS, home, key -> null);

        assertThat(paths.dataDir()).isEqualTo(Path.of("/Users/alice/Library/Application Support/YTD4j"));
        assertThat(paths.binDir()).isEqualTo(Path.of("/Users/alice/Library/Application Support/YTD4j/bin"));
        assertThat(paths.logsDir()).isEqualTo(Path.of("/Users/alice/Library/Logs/YTD4j"));
        assertThat(paths.settingsFile()).isEqualTo(Path.of("/Users/alice/Library/Application Support/YTD4j/config/settings.json"));
    }

    @Test
    void resolvesLinuxXdgDirectoriesWithOverrides() {
        Path home = Path.of("/home/alice");
        Map<String, String> env = Map.of(
                "XDG_DATA_HOME", "/custom/data",
                "XDG_CONFIG_HOME", "/custom/config",
                "XDG_STATE_HOME", "/custom/state"
        );

        AppPaths paths = AppPaths.resolve(OsPlatform.LINUX, home, env::get);

        assertThat(paths.dataDir()).isEqualTo(Path.of("/custom/data/ytd4j"));
        assertThat(paths.binDir()).isEqualTo(Path.of("/custom/data/ytd4j/bin"));
        assertThat(paths.configDir()).isEqualTo(Path.of("/custom/config/ytd4j"));
        assertThat(paths.logsDir()).isEqualTo(Path.of("/custom/state/ytd4j/logs"));
    }
}
