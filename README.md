<p align="center">
  <img src="https://raw.githubusercontent.com/unnatx-labs/YTD4j/main/packaging/icons/ytd4j.png" alt="YTD4j Logo" width="96" height="96">
</p>

<h1 align="center">YTD4j</h1>

<p align="center">
  A clean, robust, cross-platform YouTube video &amp; playlist downloader built in <strong>Java 21 + Swing (FlatLaf + MigLayout) + Spring Context</strong> by <a href="https://github.com/unnatx-labs"><strong>unnatx-labs</strong></a>.
</p>

<p align="center">
  <a href="https://github.com/unnatx-labs/YTD4j/actions/workflows/ci.yml"><img src="https://github.com/unnatx-labs/YTD4j/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/unnatx-labs/YTD4j/releases"><img src="https://img.shields.io/github/v/release/unnatx-labs/YTD4j?include_prereleases&label=Release" alt="Release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT"></a>
  <a href="https://adoptium.net/"><img src="https://img.shields.io/badge/Java-21%20LTS-orange.svg" alt="Java 21"></a>
</p>

---

## Demo

https://github.com/user-attachments/assets/de4be69c-4118-4342-8510-4f779162b750

---

## Features

- **Single Videos & Full Playlists** — Fast flat-playlist probing with search filtering, checkboxes, and range selection (`1-10, 15`).
- **Smart Quality Presets & Exact Formats** — Download in Best Quality, 4K, 1440p, 1080p, 720p, 480p, Audio Only (MP3 / M4A / Opus), or pick any exact `yt-dlp` format stream and output container (`mp4`, `mkv`, `webm`).
- **Concurrent Download Queue** — Configurable parallel downloads with live progress bars, transfer speed, ETA, post-processing status, live cancellation (with full process-tree cleanup), and one-click retry.
- **Zero-Prerequisite Setup** — Native installers bundle a minimal Java 21 runtime (`jlink` + `jpackage`). Inside the app, YTD4j automatically downloads and updates `yt-dlp` and `ffmpeg` (or uses your custom paths / system `PATH`).
- **Subtitles, Metadata & Rate Limiting** — Embed subtitles (including auto-generated captions by language pattern), metadata, thumbnails, and optional bandwidth throttling (`--limit-rate`).
- **Searchable Download History** — Automatically persists completed downloads with quick actions to open file, open folder, copy URL, or re-download.
- **Modern Cross-Platform UI** — Crisp FlatLaf themes (**Light / Dark / System**), custom vector SVG icons, drag-and-drop URL support, and global keyboard shortcuts.

---

## Installation

Download the latest native package from the [**GitHub Releases**](https://github.com/unnatx-labs/YTD4j/releases) page. **Java is bundled inside every package** — no separate JDK installation is required.

### Windows (`x64`)
- **Scoop**:
  ```powershell
  scoop bucket add unnatx-labs https://github.com/unnatx-labs/scoop-bucket
  scoop install unnatx-labs/ytd4j
  ```
- **Installer**: Download `YTD4j-<version>-windows-x64.msi` and run the wizard (creates Start Menu & optional Desktop shortcuts, supports clean in-place upgrades).
- **Portable**: Download `YTD4j-<version>-windows-x64-portable.zip`, extract anywhere, and run `YTD4j.exe`.

### macOS (`arm64`)
- **Homebrew Cask**:
  ```bash
  brew tap unnatx-labs/tap
  brew install --cask ytd4j
  ```
- **DMG Installer**: Download `YTD4j-<version>-macos-arm64.dmg`, open it, and drag **YTD4j.app** to **Applications**.
- > **Note (Unsigned Open-Source Build):** On first launch, macOS Gatekeeper may warn that the app is from an unidentified developer. Right-click `YTD4j.app` → **Open**, or run:
  > ```bash
  > xattr -dr com.apple.quarantine /Applications/YTD4j.app
  > ```

### Linux (`x64`)
- **Flatpak (Any Linux Distro)**:
  ```bash
  flatpak remote-add --if-not-exists --user flathub https://dl.flathub.org/repo/flathub.flatpakrepo
  flatpak remote-add --if-not-exists --user unnatx-labs https://unnatx-labs.github.io/flatpak-repo/unnatx-labs.flatpakrepo
  flatpak install --user unnatx-labs io.github.unnatx_labs.YTD4j
  flatpak run io.github.unnatx_labs.YTD4j
  ```
- **APT Repository (Ubuntu / Debian / Linux Mint)**:
  ```bash
  echo "deb [arch=amd64 trusted=yes] https://unnatx-labs.github.io/apt-repo stable main" | sudo tee /etc/apt/sources.list.d/unnatx-labs.list
  sudo apt update
  sudo apt install ytd4j
  ```
- **Direct `.deb` Package**:
  ```bash
  sudo apt install ./YTD4j-<version>-linux-x64.deb
  ```
- **Portable (`tar.gz`)**:
  ```bash
  tar -xzf YTD4j-<version>-linux-x64-portable.tar.gz
  ./YTD4j/bin/YTD4j
  ```
- **Arch AUR / Winget**: Ready-to-submit manifests are included in [`packaging/`](packaging/DISTRIBUTION.md).

### Verify Downloads (SHA-256)
Every release includes a `SHA256SUMS.txt` file:
```bash
sha256sum -c SHA256SUMS.txt --ignore-missing
```

---

## Keyboard Shortcuts

| Action | Windows / Linux | macOS |
| --- | --- | --- |
| Focus URL input | `Ctrl + L` | `Cmd + L` |
| Paste URL from clipboard & Fetch | `Ctrl + Shift + V` | `Cmd + Shift + V` |
| Switch to Downloader tab | `Ctrl + 1` | `Cmd + 1` |
| Switch to History tab | `Ctrl + 2` | `Cmd + 2` |
| Open Settings | `Ctrl + ,` | `Cmd + ,` |
| Exit | `Ctrl + Q` | `Cmd + Q` |

> You can also **drag and drop** any YouTube link directly from your browser onto the Downloader window.

---

## Architecture

YTD4j follows **Hexagonal Architecture (Ports & Adapters)** with an **Event-Driven Swing UI**. Layer boundaries and cycle freedom are automatically enforced on every build by **ArchUnit** ([`ArchitectureTest`](src/test/java/com/unnatxlabs/ytd4j/architecture/ArchitectureTest.java)):

```mermaid
flowchart LR
    UI["ui<br/>(Swing · FlatLaf · MigLayout)"] --> IN["application.port.in<br/>(Use Cases)"]
    IN --> SVC["application.service<br/>(Pure Java Services)"]
    SVC --> DOM["domain<br/>(Pure Java Models & Events)"]
    SVC --> OUT["application.port.out<br/>(SPI Ports)"]
    INFRA["infrastructure<br/>(Spring · yt-dlp · Process · JSON)"] --> OUT
    INFRA --> DOM
    INFRA -. "Domain Events" .-> BRIDGE["SwingEdtEventBridge"]
    BRIDGE -. "EDT-Safe Dispatch" .-> UI
```

- **`domain`** — Pure Java records, state machine (`DownloadTask`), domain events, and exceptions (zero framework imports).
- **`application`** — Inbound use cases, outbound ports, and pure Java services (zero Swing, Spring, or Jackson imports).
- **`infrastructure`** — Spring wiring (`AppConfig`), `ProcessExecutor` (virtual threads + descendant tree cleanup), `yt-dlp` command builder & parsers, managed binary downloader, and atomic JSON repositories.
- **`ui`** — Swing views updated strictly on the Event Dispatch Thread via `SwingEdtEventBridge`.

---

## Data & Log Locations

YTD4j stores settings, history, managed binaries, and logs in OS-standard directories:

| OS | Config / Data / Logs |
| --- | --- |
| **Windows** | `%APPDATA%\YTD4j` (config) · `%LOCALAPPDATA%\YTD4j` (binaries, history, logs) |
| **macOS** | `~/Library/Application Support/YTD4j` · `~/Library/Logs/YTD4j` |
| **Linux** | `~/.config/ytd4j` · `~/.local/share/ytd4j` · `~/.cache/ytd4j` (XDG-compliant) |

---

## Development & Local Packaging

### Prerequisites
- **JDK 21+** (Temurin / Oracle / OpenJDK)
- **Apache Maven 3.9+**

### Build, Test & Architecture Verification
```bash
mvn clean verify
```

### Run Locally
```bash
mvn exec:java
```

### Build Native Packages Locally
```powershell
# Windows (portable ZIP; use -Type all to also build .msi with WiX Toolset v3)
.\packaging\package-windows.ps1 -Type portable-zip
```
```bash
# macOS (.dmg)
./packaging/package-macos.sh

# Linux (.deb + portable .tar.gz)
./packaging/package-linux.sh --type all
```

---

## Versioning & Releases

YTD4j follows **Semantic Versioning (`SemVer 2.0.0`)** and **Conventional Commits**.
Pushing a tag like `v0.1.0` automatically triggers [`.github/workflows/release.yml`](.github/workflows/release.yml) to verify all tests, build native Windows/macOS/Linux packages, generate `SHA256SUMS.txt`, and publish the GitHub Release.

See [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), and [CHANGELOG.md](CHANGELOG.md).

---

## Disclaimer

YTD4j is an independent, open-source project built by **unnatx-labs** for **educational and learning purposes** (demonstrating clean Java 21 desktop architecture, Hexagonal Architecture, Swing UI engineering, and cross-platform native packaging).

YTD4j is a graphical front-end wrapper around [`yt-dlp`](https://github.com/yt-dlp/yt-dlp) and [`ffmpeg`](https://ffmpeg.org/) and is not affiliated with YouTube or Google. Please use this tool responsibly and only download media that you own, have explicit permission to download, or that is available under a permissive license (such as Creative Commons or public domain), in compliance with applicable laws and the terms of service of the source platform.

---

## License

Licensed under the [MIT License](LICENSE) © 2026 [unnatx-labs](https://github.com/unnatx-labs).
