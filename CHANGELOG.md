# Changelog

All notable changes to Vesper VPS are documented here.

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
