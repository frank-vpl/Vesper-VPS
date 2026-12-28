# Validation record

## Verified for this source update

- Started from the 92 source files at commit `2d2fccb66769407d4b71d35faa9fb8c9a482616b` (0.3.0).
- Compiled the Java terminal engine and standalone checks with JDK 21 targeting Java 17. Verified shell exit, channel EOF, missing status, transport loss, command matching, history filters, wrapped prompts and stale selections.
- Ran an isolated interactive Bash in a local pseudo-terminal. Checked the visible prompt and the expected statuses for `exit`, Ctrl+D and `exit 7` with the production Java terminal and exit logic.
- Exercised 50,000 randomized terminal operations, 100,000 output lines and concurrent output, resizing and frame access.
- Parsed 35 Kotlin and Gradle Kotlin files for syntax using Tree-sitter. Validated XML resources and the same 215 string keys across eight locales.
- Checked the wrapper JAR against the repository checksum.

## Limitations

The Gradle wrapper could not download Gradle 9.4.1 in the build environment and the Android SDK was unavailable. The syntax check does not verify Kotlin types or Android integration. APK assembly, Gradle unit tests, Android lint, device UI checks, live SSH and SFTP, and performance measurements remain unverified for this update.

See [Building](Building.md) for reproduction steps.

## Release test checklist

| Test | Expected |
|---|---|
| Gradle sync + compile | Android debug build completes without compiler/linker errors; unit tests and lint pass |
| OS compatibility | Use API 23, 26, 29, 33, 35, 36 and 37 emulators; verify install, startup, permission flow and insets |
| OEM / memory | Physical Xiaomi HyperOS/MIUI with restricted and unrestricted battery; low-RAM Android phone; measure startup, rendering, repeated connect/disconnect and memory |
| Layout | Portrait compact phone, landscape, tablet split-view, 200% font, RTL Arabic/Persian, dark/light/system |
| SSH trust | Unknown key shows exact independently verifiable SHA-256; rejection blocks; accepted pin persists; changed key blocks even on retry |
| Auth | Test password, RSA PEM, encrypted private key and modern OpenSSH key types; test failed auth and passphrase |
| Shell exit | Enable reconnect, try exit and Ctrl+D at an empty prompt and verify no new login. Repeat with two sessions and a nested shell. |
| Suggestions | Check prefix matches, insert without Return, disable and relaunch, switch hosts, try a server without SFTP and test hidden input. |
| Fleet and snippets | Resume each of two shells on the same host, use search and group filters, insert a snippet, review multiline commands and test editing. |
| About | Open Telegram, GitHub and email, including a device without a mail app. |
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
