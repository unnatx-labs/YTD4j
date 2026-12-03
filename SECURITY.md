# Security Policy

## Supported Versions

Security fixes are released on the latest minor version of **YTD4j**.

| Version | Supported |
| ------- | --------- |
| `0.1.x` | Yes       |

## Reporting a Vulnerability

If you discover a security vulnerability in YTD4j, **please do not open a public GitHub issue**.

Instead, report it privately using GitHub Security Advisories:
- Go to **https://github.com/unnatx-labs/YTD4j/security/advisories/new**
- Include a clear description of the issue, steps to reproduce, and any relevant OS/version details.

We will acknowledge reports within **72 hours** and work with you on a coordinated fix and disclosure timeline.

## Security Design Highlights

YTD4j applies defense-in-depth practices when interacting with external CLI tools and archives:
- **No Shell Invocation**: `yt-dlp` and `ffmpeg` are always spawned directly via `ProcessBuilder` argument lists (`YtDlpCommandBuilder`), never via `cmd.exe /c` or `sh -c`.
- **Argument Injection Protection**: User-provided URLs are always placed after `--` (end-of-options marker).
- **Zip-Slip Protection**: Managed archive extraction (`ArchiveExtractor`) normalizes and verifies every entry stays strictly inside the target extraction directory.
- **Atomic File Writes**: Settings and download history are written to temporary files and swapped atomically to prevent partial/corrupted state.
- **Verifiable Releases**: Every GitHub Release includes a `SHA256SUMS.txt` checksum file for all native installers and portable archives.
