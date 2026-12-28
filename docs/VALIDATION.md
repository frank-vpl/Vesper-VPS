# Validation record

## Verified for this source update

- Confirmed the source baseline against all 87 files from commit b32c741d92427989b748284e0841bb049a6e894c.
- Compiled the Java terminal engine and standalone checks with JDK 21 using Java 17 source and bytecode settings. Checked cursor movement, rendering attributes, erase commands, partial escape sequences, split UTF-16 surrogates, wide cells, alternate screens, reflow, pinned scrollback and copy-on-write frames.
- Tested 50,000 deterministic randomized operations, 100,000 output lines, and another 5,000 writes with concurrent frame access and resizing. A 24-row frame exposed 24 visible rows with the total buffer capped at 1,500.
- Parsed the Kotlin and Gradle Kotlin source with Tree-sitter. Parsed XML and verified references and key parity for 208 string keys across eight locales.
- Checked the wrapper JAR against the checksum included in the repository.

## Limitations

The Gradle wrapper could not fetch the Gradle 9.4.1 distribution in the build environment. The Android SDK was unavailable. Kotlin type checking, Android compilation, Gradle JUnit, lint, device and emulator testing, signing, live SSH/SFTP, and end-to-end performance measurements remain pending. Syntax parsing and standalone JVM tests cannot establish Android integration or application speed. No live server was accessed.

Run the commands in [Building](Building.md) and use the checks below before release.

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
| Terminal | Direct IME and hardware keys, Ctrl+C, Tab, shell history, masked editor, multiline review, rapid input, alternate screens and pinch zoom |
| Session controls | Back keeps a shell open, plus creates an independent shell, session switcher preserves output, disconnect targets only the selected shell |
| Terminal layout | Verify keyboard animation, transient bars, rotation, small landscape windows, long press, scrollback and follow mode |
| Performance | Compare frame times, input latency, allocations and battery use against the original build on the same devices |
| Key vault | Device Keystore works from API 23 onward; failure preserves file; relaunch and rotation preserve data |
| Backup | Wrong passphrase/malformed ZIP/nonmatching entry/oversize file fail without mutation; restore closes sessions and clears trust keys |
| SFTP | Select a local test fixture, upload, download, compare checksum externally; test existing destination, interruption and partial file handling |
| Tunnel | Loopback binding only, valid and invalid port requests, remote inaccessible, cleanup on disconnect |
| Foreground | Active session notification and disconnect-all; restricted notification permission, background switching, process kill |
| Security | Independent review of crypto, authentication, backup integrity, UI secret handling, dependencies, and race conditions |

Only proceed to production VPS credentials or app-store release after these checks.
