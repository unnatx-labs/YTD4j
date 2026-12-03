# Changelog

All notable changes to **YTD4j** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0] - 2026-12-03

Initial release of **YTD4j** by **unnatx-labs**.

### Added
- **Architecture & Foundation**: Maven + Java 21 LTS, Spring Context, FlatLaf 3, MigLayout 11, Jackson, and Logback in a Hexagonal Architecture (`domain`, `application`, `infrastructure`, `ui`) enforced by ArchUnit tests.
- **Cross-Platform Runtime & Themes**: OS detection (`OsPlatform`), OS-standard storage paths (`AppPaths`), EDT-safe event bridge (`SwingEdtEventBridge`), and persisted Light / Dark / System themes (`ThemeManager`).
- **Process Engine & Managed Binaries**: Virtual-thread `ProcessExecutor` with timeouts and full descendant tree termination; one-click download and update of `yt-dlp` and `ffmpeg` (`ManagedBinaryAdapter`, Zip-Slip-safe `ArchiveExtractor`, `BinarySetupDialog`, and live clickable status bar).
- **Media Probing & Playlists**: Single video and flat-playlist discovery (`YtDlpCommandBuilder`, `YtDlpJsonParser`, `MediaProbeService`), async thumbnail preview (`MediaPreviewPanel`), quality presets + exact format selector, and searchable `PlaylistPickerDialog` with range parsing (`1-10, 15`).
- **Concurrent Download Queue**: State-machine-guarded `DownloadTask`, configurable concurrency (`DownloadQueueService`), structured `yt-dlp` progress parsing (`YtDlpProgressParser`), live progress cards (`DownloadItemCard`) with speed, ETA, cancel, retry, and open-folder.
- **History & Advanced Options**: Atomic JSON settings and download history (`JsonSettingsRepository`, `JsonHistoryRepository`), searchable `HistoryPanel` (open file, open folder, copy URL, re-download), subtitle embedding (`--write-subs`, `--write-auto-subs`, `--sub-langs`, `--embed-subs`), and speed rate limiting (`--limit-rate`).
- **UX Polish & Hardening**: Custom vector SVG icons (`AppIcons`), drag-and-drop URL support, missing-binaries setup banner, global keyboard shortcuts, active-download exit confirmation, and global uncaught exception logging.
- **Native Packaging & CI/CD**: Self-contained `jlink` + `jpackage` scripts for Windows (`.msi` + portable `.zip`), macOS (`.dmg`), and Linux (`.deb` + portable `.tar.gz`), native platform icons, multi-OS CI workflow, and tag-triggered GitHub Release pipeline with `SHA256SUMS.txt`.
