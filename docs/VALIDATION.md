# Validation record

## Verified in this workspace

- Kotlin 2.2.21 standalone JVM compilation of domain, data, SSH manager, strict host-key repository, terminal buffer and key generator against JSch 0.2.26, coroutines and JSON. Android-only classes were supplied by minimal JVM harness stubs; these stubs are **not** shipped in the application and are not Android integration tests.
- 9 JUnit checks: versioned vault round-trip; invalid host rejection; duplicate host ID rejection; encrypted ZIP round-trip plus wrong-passphrase rejection; terminal escape and carriage-return processing; bounded scrollback; SSH endpoint parsing and rejection; RSA private/public key generation with JSch identity parsing; bounded reconnect backoff.
- 164 resource keys in each of 8 languages, all referenced Android string IDs exist, XML parsed successfully.
- Official Gradle wrapper JAR checksum matches the downloaded Gradle 8.13 wrapper checksum; distribution SHA-256 pinned in wrapper properties.

## Not verified here

The workspace had insufficient writable disk to install the Android toolchain (SDK, build tools, Gradle distribution and dependencies). No APK was built, installed, signed, or launched. No live server was accessed, no Android device/emulator tests were run, and no UI screenshots were rendered. The standalone core tests do not establish Android runtime, Compose compilation, security, or SSH interoperability.

## Release test checklist

| Test | Expected |
|---|---|
| Gradle sync + compile | Android debug build completes without compiler/linker errors; unit tests and lint pass |
| OS compatibility | Use API 23, 26, 29, 33, 35, 36 and 37 emulators; verify install, startup, permission flow and insets |
| OEM / memory | Physical Xiaomi HyperOS/MIUI with restricted and unrestricted battery; low-RAM Android phone; measure startup, rendering, repeated connect/disconnect and memory |
| Layout | Portrait compact phone, landscape, tablet split-view, 200% font, RTL Arabic/Persian, dark/light/system |
| SSH trust | Unknown key shows exact independently verifiable SHA-256; rejection blocks; accepted pin persists; changed key blocks even on retry |
| Auth | Test password, RSA PEM, encrypted private key and modern OpenSSH key types; test failed auth and passphrase |
| Reconnect | Switch Wi-Fi/cellular, airplane mode, packet loss and server restart; no commands replay and no tunnels persist silently |
| Terminal | UTF-8, ANSI split chunks, line erase, control keys, password masking; document limitations for vim/top/tmux and raw keyboard |
| Key vault | Device Keystore works from API 23 onward; failure preserves file; relaunch and rotation preserve data |
| Backup | Wrong passphrase/malformed ZIP/nonmatching entry/oversize file fail without mutation; restore closes sessions and clears trust keys |
| SFTP | Select a local test fixture, upload, download, compare checksum externally; test existing destination, interruption and partial file handling |
| Tunnel | Loopback binding only, valid and invalid port requests, remote inaccessible, cleanup on disconnect |
| Foreground | Active session notification and disconnect-all; restricted notification permission, background switching, process kill |
| Security | Independent review of crypto, authentication, backup integrity, UI secret handling, dependencies, and race conditions |

Only proceed to production VPS credentials or app-store release after these checks.
