<div align="center">

[English](README.md) · [فارسی](README.fa.md) · [中文](README.zh.md) · [Русский](README.ru.md)

<img src="docs/brand/vesper.svg" width="120" alt="Vesper VPS logo" />

# Vesper VPS

**A native Android SSH and VPS manager — fleet, terminal, SFTP, tunnels and an encrypted credential vault, with no account and no cloud.**

[![Latest release](https://img.shields.io/github/v/release/frank-vpl/Vesper-VPS?style=for-the-badge&label=Latest%20release&color=101719)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/frank-vpl/Vesper-VPS/total?style=for-the-badge&label=Downloads&color=73E2BE)](https://github.com/frank-vpl/Vesper-VPS/releases)
[![Android](https://img.shields.io/badge/Android-6.0%2B-3ddc84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/frank-vpl/Vesper-VPS/releases/latest)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=for-the-badge)](LICENSE)

[![Stars](https://img.shields.io/github/stars/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/stargazers)
[![Forks](https://img.shields.io/github/forks/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/forks)
[![Issues](https://img.shields.io/github/issues/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/issues)
[![Last commit](https://img.shields.io/github/last-commit/frank-vpl/Vesper-VPS?style=flat-square)](https://github.com/frank-vpl/Vesper-VPS/commits)

[Download](https://github.com/frank-vpl/Vesper-VPS/releases/latest) · [Getting started](docs/Getting-Started.md) · [Documentation](docs/README.md) · [Changelog](CHANGELOG.md) · [Discussions](https://github.com/frank-vpl/Vesper-VPS/discussions)

</div>

---

- **Reading and copying** — tap the book icon to scroll without typing, search or select all output, and jump to the top or bottom. Long-press the terminal to select text and drag the handles across lines; soft-wrapped lines copy as one command. Use the pencil to return to Edit mode.
- **Server status** — open Metrics from the session menu for the Linux distribution, kernel, architecture, uptime, CPU topology and activity, load, available memory, swap, root disk and network counters in one on-demand request.
- **Sessions, snippets and command completion** — resume a session from Fleet with one tap, filter and search hosts, use quick connect, and insert or run searchable snippets from Toolkit or below the terminal. Tap a suggestion to complete a previous command from that server's history, or disable suggestions in **Settings → Terminal → Command autocomplete**. A normal shell exit closes the session, while a lost connection can still retry.
- **Full-screen terminal** — direct input, session switcher, two extended keyboard layouts, output search, paste review and pinch zoom, backed by a bounded VT screen with ANSI colors, alternate-screen handling, application cursor keys and resize support. See the [terminal guide](docs/Terminal.md).
- **Hide-IP by default** — host/session lists mask addresses (for example `*****.89`) with an eye toggle; edit forms and connections keep the real address.

## Highlights

- **Fleet first** — hosts with search, favorites, tappable groups, a searchable group picker in add/edit host, notes, OS badges and quick SSH endpoint parsing
- **Real SSH sessions** — multiple sessions, password and key authentication, strict host-key verification with first-use fingerprint confirmation
- **Terminal + SFTP** — PTY terminal with special keys and snippets, plus SFTP browsing, upload and download
- **Encrypted vault** — device-encrypted credentials, RSA-3072 key generation and passphrase-protected encrypted backups
- **No account, no ads, no analytics, no cloud** — your servers and secrets stay on your device
- **8 languages** — English, Persian and Arabic with RTL, Simplified Chinese, Russian, Turkish, German and French

- **Themes, keyboard, saved passwords and SFTP** — 43 terminal themes with live previews, a complete extra keyboard (F1–F12, sticky Ctrl/Alt/Shift, symbols), editable snippets with Insert/Run, saved host passwords in the encrypted vault with `root` as the default username, and SFTP upload/download progress with percent, sizes, speed, ETA and cancel; long-press a remote file or folder to copy, move, rename or delete it

## Screenshots

<div align="center">

<img src="docs/screenshots/fleet-dark.jpg" width="19%" alt="Fleet in dark mode" />
<img src="docs/screenshots/terminal.jpg" width="19%" alt="Terminal with neofetch" />
<img src="docs/screenshots/keyboard.jpg" width="19%" alt="Extra keyboard with F1-F12" />
<img src="docs/screenshots/metrics.jpg" width="19%" alt="Server metrics" />
<img src="docs/screenshots/files.jpg" width="19%" alt="SFTP file browser" />

<img src="docs/screenshots/sessions-dark.jpg" width="19%" alt="Session tools in dark mode" />
<img src="docs/screenshots/themes.jpg" width="19%" alt="Terminal theme picker" />
<img src="docs/screenshots/terminal-light.jpg" width="19%" alt="Terminal in light theme" />
<img src="docs/screenshots/terminal-dracula.jpg" width="19%" alt="Terminal in Dracula theme" />
<img src="docs/screenshots/snippets.jpg" width="19%" alt="Snippets in Toolkit" />

<img src="docs/screenshots/credentials.jpg" width="19%" alt="Encrypted credentials" />
<img src="docs/screenshots/settings.jpg" width="19%" alt="Security, hide IP and backup settings" />
<img src="docs/screenshots/fleet-light.jpg" width="19%" alt="Fleet in light mode" />
<img src="docs/screenshots/sessions-light.jpg" width="19%" alt="Session tools in light mode" />

</div>

> Real screenshots from the Android app. Server addresses and hostnames are blurred for privacy.

## Overview

Vesper VPS is a native Kotlin and Jetpack Compose app for managing your own VPS fleet from Android. Add hosts, connect over SSH, run commands in a terminal, move files over SFTP, check Linux server health on demand and open local TCP port forwards — all from one Material 3 interface designed for compact phones, tablets and constrained devices.

## Features

### Fleet and connection

- Host creation, edit and delete with search, favorites, grouping, recent sort, notes and 24 colored operating-system badges
- Quick connect by pasting an SSH command or URI
- Multiple SSH sessions with password or SSH key authentication
- First-use SHA-256 host fingerprint confirmation and strict verification afterwards; a changed key is blocked, never silently replaced
- Explicit reconnect and retry with bounded exponential backoff and jitter

### Terminal, files and tunnels

- PTY terminal with streaming UTF-8 output, bounded scrollback, ANSI cursor/erase parsing, Ctrl/Tab/Esc/arrows/function keys, masked input and snippets inserted for review before sending
- SFTP directory browsing, folder creation, upload and download through Android Storage Access Framework — no broad filesystem permissions
- [On-demand Linux metrics](docs/Terminal.md#server-metrics) with CPU activity, load, system details and network throughput over SSH
- Local TCP SSH forwarding bound to 127.0.0.1, added and removed while connected

### Vault, backup and privacy

- Device-encrypted reusable passwords and private keys, key-file import and RSA-3072 key generation with a copyable public key
- Passphrase-protected authenticated ZIP backup and restore of hosts, credentials, groups and snippets
- Known-host management, optional screenshot protection and bounded activity history without command logs
- No account, advertisements, analytics, embedded web views or cloud dependency; OS cloud backup is disabled

### Experience

- Navy and mint Material 3 identity with light, dark and system appearance
- Bottom navigation on phones; navigation rail and two-pane fleet on expanded tablets
- 8 interface languages including Persian and Arabic RTL; terminal endpoints and output stay LTR
- Foreground-service notification for active sessions, optional keepalive and a low-power mode

## Download

Get the latest signed APK from [GitHub Releases](https://github.com/frank-vpl/Vesper-VPS/releases/latest). Vesper VPS requires Android 6.0 (API 23) or newer. There is one universal APK for every architecture — the app contains no native libraries.

| Build | Who it is for |
| --- | --- |
| **universal** | Every Android device — the only build you need |

> Verify your download against the SHA-256 checksum published with each release before installing.

## Getting started

1. **Download and install** the universal APK from the [latest release](https://github.com/frank-vpl/Vesper-VPS/releases/latest).
2. **Add a credential** in Toolkit → Credentials, or use a temporary password/key, then add your host in Fleet.
3. **Connect and verify** — on first connection, independently check the displayed SHA-256 host fingerprint against your server or provider before accepting it.

## Project status

Vesper VPS is under active public development. Its terminal engine is checked with standalone JVM tests and CI build/test/lint; full xterm compatibility is not guaranteed, so advanced curses/TUI programs may still need work. Test with non-critical servers first and report issues with your Android version and device model.

## Build from source

Requirements: JDK 17, Android SDK platform 37 and Build Tools 36.0.0.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

CI builds, tests, signs and publishes releases through GitHub Actions — see `.github/workflows/android.yml`.

## Tech stack

- **UI** — Kotlin · Jetpack Compose · Material 3
- **SSH** — mwiede JSch fork · SFTP · local port forwarding
- **Storage** — Android Keystore · AES-256-GCM encrypted vault
- **Build** — Gradle · GitHub Actions

## Developer

**Hossein Pira** — Telegram [@h3dev](https://t.me/h3dev) · GitHub [@frank-vpl](https://github.com/frank-vpl) · h3dev.pira@gmail.com

## License

Vesper VPS is free software licensed under the [GNU General Public License v3.0](LICENSE). Third-party components and their licenses are listed in [licenses/README.md](licenses/README.md).
