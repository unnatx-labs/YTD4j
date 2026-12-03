# Changelog

All notable changes to **YTD4j** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Project foundation with Maven, Java 21 LTS, Spring Context, FlatLaf, MigLayout, Jackson, and Logback.
- Hexagonal architecture package layout (`domain`, `application`, `infrastructure`, `ui`) enforced by ArchUnit tests.
- Cross-platform OS detection (`OsPlatform`) and OS-standard application paths (`AppPaths`).
- Event-driven Swing EDT bridge (`SwingEdtEventBridge`) and persisted `ThemeManager` (Light / Dark / System).
- Initial runnable Swing shell (`MainFrame`, `AppMenuBar`, `StatusBarPanel`, `AboutDialog`).
- Multi-OS GitHub Actions CI workflow (Windows, macOS, Linux).
- Robust cross-platform `ProcessExecutor` with concurrent virtual-thread output streaming, timeouts, and descendant tree cleanup.
- Atomic JSON settings persistence (`JsonSettingsRepository`, `SettingsService`, `SettingsDialog`).
- Managed `yt-dlp` and `ffmpeg` binary manager (`ManagedBinaryAdapter`, OS download strategies, Zip-Slip-safe `ArchiveExtractor`, `BinarySetupDialog`, and live clickable status bar indicator).
- Media probing and format discovery (`YtDlpCommandBuilder`, `YtDlpJsonParser`, `MediaProbeService`) supporting both single videos and fast flat-probed playlists.
- Downloader workspace UI (`UrlInputPanel`, `MediaPreviewPanel` with async thumbnail preview & preset/exact format selection, and `PlaylistPickerDialog` with search filter & range picking).
- Concurrent download queue engine (`DownloadTask` state machine, `DownloadQueueService`, `YtDlpProgressParser`, live cancellation & retry).
- Live progress queue UI (`DownloadQueuePanel`, `DownloadItemCard` with real-time progress bar, speed, ETA, status badges, retry, cancel, and open-folder).
- Persisted download history (`JsonHistoryRepository`, `HistoryService`, searchable `HistoryPanel` with open file, open folder, copy URL, re-download, and clear actions).
- Subtitle download/embedding (`--write-subs`, `--write-auto-subs`, `--sub-langs`, `--embed-subs`) and download speed rate limiting (`--limit-rate`) in `SettingsDialog` and `YtDlpCommandBuilder`.
- Custom vector SVG icons (`AppIcons` via `FlatSVGIcon`), drag-and-drop URL support, missing-binaries setup banner, and global keyboard shortcuts (`Ctrl/Cmd+L`, `Ctrl/Cmd+Shift+V`, `Ctrl/Cmd+1`, `Ctrl/Cmd+2`).
- Native self-contained packaging via `jlink` + `jpackage` (`packaging/package-windows.ps1`, `packaging/package-macos.sh`, `packaging/package-linux.sh`, shared `packaging/jlink-modules.txt`, and native `.ico`/`.icns`/`.png` icons via `packaging/GenerateIcons.java`).
- Tag-triggered multi-OS GitHub Actions release pipeline (`.github/workflows/release.yml`) building Windows (`.msi` + portable `.zip`), macOS (`.dmg`), and Linux (`.deb` + portable `.tar.gz`) installers with `SHA256SUMS.txt`.
