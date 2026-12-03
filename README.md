# YTD4j

[![CI](https://github.com/unnatx-labs/YTD4j/actions/workflows/ci.yml/badge.svg)](https://github.com/unnatx-labs/YTD4j/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://adoptium.net/)

A clean, robust, cross-platform YouTube video & playlist downloader built in **Java 21 + Swing (FlatLaf + MigLayout) + Spring Context** by **[unnatx-labs](https://github.com/unnatx-labs)**.

YTD4j wraps [`yt-dlp`](https://github.com/yt-dlp/yt-dlp) and [`ffmpeg`](https://ffmpeg.org/) behind an intuitive desktop UI, complete with managed binary downloads, one-click `yt-dlp` updates, concurrent download queues, and native installers for **Windows**, **macOS**, and **Linux**.

---

## Architecture

YTD4j follows **Hexagonal Architecture (Ports & Adapters)** with strict layer boundaries automatically enforced by **ArchUnit**:

- **`domain`** — Pure Java models, state machine, domain events, and exceptions (zero framework dependencies).
- **`application`** — Use cases (inbound ports), outbound ports (SPIs), and application services (zero UI or infrastructure dependencies).
- **`infrastructure`** — Spring wiring, `ProcessExecutor`, `yt-dlp`/`ffmpeg` adapters, managed binary downloader, and JSON persistence.
- **`ui`** — Responsive Swing views built with FlatLaf & MigLayout, updated exclusively on the Swing EDT via `SwingEdtEventBridge`.

---

## Tech Stack

- **Language**: Java 21 LTS
- **Build**: Apache Maven
- **DI & Events**: Spring Context 6
- **UI**: Swing · FlatLaf 3 (Light / Dark / System) · MigLayout 11
- **Serialization & Logging**: Jackson · SLF4J + Logback
- **Testing**: JUnit 5 · Mockito · AssertJ · ArchUnit
- **Packaging**: `jlink` + `jpackage` (Windows `.msi`/`.exe`, macOS `.dmg`, Linux `.deb`)

---

## Getting Started (Development)

### Prerequisites
- JDK 21 or newer
- Apache Maven 3.9+

### Build & Test
```bash
mvn clean verify
```

### Run Locally
```bash
mvn exec:java
```

---

## Versioning & Releases

YTD4j uses **Semantic Versioning (`SemVer 2.0.0`)** and **Conventional Commits**.  
See [CONTRIBUTING.md](CONTRIBUTING.md) and [CHANGELOG.md](CHANGELOG.md) for details.

---

## License

Licensed under the [MIT License](LICENSE) © 2026 [unnatx-labs](https://github.com/unnatx-labs).
