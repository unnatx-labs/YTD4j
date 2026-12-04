# Package Manager Distribution Guide

This directory contains manifests and packaging metadata for distributing **YTD4j** across official package managers and OS repositories.

## Already Live (Managed by `unnatx-labs`)

| Platform | Manager | Repository | Install Command |
| --- | --- | --- | --- |
| **Windows** | Scoop | [`unnatx-labs/scoop-bucket`](https://github.com/unnatx-labs/scoop-bucket) | `scoop bucket add unnatx-labs https://github.com/unnatx-labs/scoop-bucket && scoop install unnatx-labs/ytd4j` |
| **macOS** | Homebrew Cask | [`unnatx-labs/homebrew-tap`](https://github.com/unnatx-labs/homebrew-tap) | `brew tap unnatx-labs/tap && brew install --cask ytd4j` |
| **Linux (Any Distro)** | Flatpak | [`unnatx-labs/flatpak-repo`](https://github.com/unnatx-labs/flatpak-repo) | `flatpak remote-add --if-not-exists --user unnatx-labs https://unnatx-labs.github.io/flatpak-repo/unnatx-labs.flatpakrepo && flatpak install --user unnatx-labs io.github.unnatx_labs.YTD4j` |
| **Linux (Ubuntu/Debian)** | APT | [`unnatx-labs/apt-repo`](https://github.com/unnatx-labs/apt-repo) | `echo "deb [arch=amd64 trusted=yes] https://unnatx-labs.github.io/apt-repo stable main" \| sudo tee /etc/apt/sources.list.d/unnatx-labs.list && sudo apt update && sudo apt install ytd4j` |

---

## Community Package Repositories (Ready-to-Submit Manifests)

### 1. Windows Winget (`packaging/winget/`)
Validated locally with `winget validate`. To submit to `microsoft/winget-pkgs`:
1. Fork [`microsoft/winget-pkgs`](https://github.com/microsoft/winget-pkgs).
2. Copy `packaging/winget/manifests/u/unnatx-labs/YTD4j/0.1.0/` into `manifests/u/unnatx-labs/YTD4j/0.1.0/` on a new branch.
3. Open a pull request against `microsoft/winget-pkgs` `master`.

Once merged, Windows users can install with:
```powershell
winget install unnatx-labs.YTD4j
```

### 2. Arch Linux AUR (`packaging/aur/`)
1. Create an account and upload your SSH key at [aur.archlinux.org](https://aur.archlinux.org/).
2. Clone the new package repo and push `packaging/aur/`:
   ```bash
   git clone ssh://aur@aur.archlinux.org/ytd4j-bin.git
   cp packaging/aur/PKGBUILD packaging/aur/.SRCINFO packaging/aur/ytd4j.desktop ytd4j-bin/
   cd ytd4j-bin && git add -A && git commit -m "Initial upload: ytd4j-bin 0.1.0" && git push
   ```

Once pushed, Arch / Manjaro / EndeavourOS users can install with:
```bash
yay -S ytd4j-bin
```

### 3. Official Flathub (`packaging/flatpak/`)
YTD4j is already installable via the live [`unnatx-labs/flatpak-repo`](https://github.com/unnatx-labs/flatpak-repo). To also publish on **Flathub**:
1. Fork [`flathub/flathub`](https://github.com/flathub/flathub) and branch from `new-pr`.
2. Add `io.github.unnatx_labs.YTD4j.yml`, `io.github.unnatx_labs.YTD4j.desktop`, and `io.github.unnatx_labs.YTD4j.metainfo.xml` (and add a screenshot URL under `<screenshots>` in the metainfo XML, as required by Flathub review).
3. Open a pull request against `flathub/flathub` (`new-pr`).
