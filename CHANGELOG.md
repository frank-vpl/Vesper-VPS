# Changelog

All notable changes to Vesper VPS are documented here.

## [0.6.1] - 2026-12-28

- Tapping a group in Toolkit now opens Fleet filtered to that group.
- Add/edit host has a searchable group picker: choose an existing group, create a new one by typing its name, or clear it to leave the host without a group.

## [0.6.0] - 2026-12-28

- Rename remote files and folders from the SFTP long-press menu. The dialog is prefilled with the current name, rejects blank names and path separators, and never overwrites an existing file or folder.

## [0.5.0] - 2026-12-28

- Select terminal text in place with a long press, adjustable handles, edge scrolling and a floating toolbar. Soft-wrapped lines copy as one command.
- Read mode hides input controls, blocks terminal writes and adds search, Select all and top and bottom shortcuts. Use the pencil for Edit mode.
- Metrics shows the detected Linux release, kernel, architecture, uptime, CPU topology and activity, load, available memory, swap, root disk and network counters in one on-demand request.

## [0.4.0] - 2026-12-28

- A shell that exits with `exit`, `logout` or Ctrl+D closes its session even if the SSH exit status arrives after EOF. A lost connection can still retry.
- Fleet now offers one-tap session resume, grouped host filters, search and quick connect. On phones, tap a server to connect and use its overflow menu for details.
- Search a compact snippets list in Toolkit or below the terminal. Tap to insert a single line, or choose Run from its menu.
- Complete commands from this server's history near the cursor. The new Terminal setting is on by default.
- About lists Hossein Pira and links to Telegram, email and GitHub.

## [0.3.0] - 2026-12-28

### Added

- Full-screen terminal with direct input, session switcher, two extended keyboard layouts, output search, paste review and pinch zoom.
- Bounded VT screen with row sharing, ANSI colors, alternate screen handling, application cursor keys and resize support.
- Session-specific redraws, blocking SSH reads on IO, ordered writes and debounced PTY resizing.
- Updated Fleet, searchable Toolkit, SFTP breadcrumbs and folder search, live appearance preview and translations across eight locales.
- Standalone terminal checks, resource validation and two offline Android Studio previews.

## [0.2.0] - 2026-12-28

### Added
- Termius/Termox-inspired terminal: polished session tabs and toolbar, 43 dark/light terminal themes with live preview cards and persisted selection.
- Complete extra keyboard with F1-F12, navigation keys, sticky Ctrl/Alt/Shift, all Ctrl-letter combinations (including direct ^I/^K and sticky Ctrl with the system keyboard) and symbols.
- Snippets can be created, edited and deleted from the terminal panel and Toolkit, with clear Insert and Run choices; multiline commands are preserved.
- Optional saved password in create/edit host, stored only inside the Android Keystore-encrypted vault, with show/hide and removal; saved credentials connect directly. Default username is now `root`.
- SFTP upload queue and download progress with percent, transferred/total sizes, speed and ETA, plus cancel that removes the partial file.
- Hide-IP is on by default in host/session lists (for example `*****.89`), with an eye toggle and Settings switch; edit forms and connections still use the real address.
- Long-press a remote file or folder for Copy, Move, Delete and Cancel; copy streams on the same server with progress/cancel, move uses SFTP rename, and non-empty folders are not deleted.

## [0.1.0] - 2026-12-28

### Added
- First public release of Vesper VPS for Android.
- Fleet management with search, favorites, groups, notes, OS badges and quick SSH endpoint parsing.
- Multiple SSH sessions with password and key authentication and strict host-key verification.
- PTY terminal with special keys, masked input, snippets and bounded scrollback.
- SFTP browsing, upload and download through Android Storage Access Framework.
- On-demand Linux server health and local TCP SSH port forwarding.
- Encrypted credential vault, RSA-3072 key generation and passphrase-protected encrypted backups.
- Material 3 interface in 8 languages, including Persian and Arabic RTL.
- Signed universal APK published through GitHub Actions with SHA-256 checksum.
- Targets and compiles against Android SDK 37.
