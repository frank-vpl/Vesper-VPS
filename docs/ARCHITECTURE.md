# Architecture and design

## Package boundaries

```
app/src/main/java/io/vesper/vps/
  VesperApp.kt             application-scoped dependency container
  MainActivity.kt          native activity, locale and edge-to-edge
  domain/                  immutable models and endpoint parser
  data/                    versioned codec, encrypted repository, backup crypto
  ssh/                     SSH runtime, strict host checks, terminal buffer,
                           SFTP/exec/forwarding, key generation, foreground service
  ui/                      ViewModel, root and adaptive navigation
    components/            theme, OS badges, accessible status, reusable cards
    screens/               feature-specific Compose screens
app/src/main/res/          8 equal string resource sets and vector launcher
app/src/test/              JVM-compatible tests
```

The app intentionally uses one Android module to keep build complexity small. The dependency direction is UI → ViewModel → repository/SSH manager → domain models; platform integrations live in data/SSH/application layers. The repository interface exposes immutable StateFlows and serialized mutations. The application owns the runtime coroutine scope, so rotation doesn't cancel SSH. UI work is lifecycle-aware; I/O, crypto, remote blocking operations, and generation run on IO. An explicit dependency container replaces reflection-heavy dependency injection.

## Storage

The device vault is a single versioned JSON snapshot encrypted with a per-install AES-256 key in Android Keystore and GCM-authenticated with associated data. Writes are serialized by a coroutine mutex and use Android AtomicFile, and state updates after commit. A failed decrypt does not create an empty replacement. OS cloud backup is disabled. A 16 MiB decoded backup limit and entity-count limits bound imported data. This snapshot store is simple for small/medium personal vaults; a larger enterprise vault should migrate to an audited transactional database with paged queries.

Portable backup format: ZIP with precisely one entry `vesper-v1.enc`. Unencrypted header contains format name + 16-byte random salt; ciphertext contains 12-byte GCM nonce and authenticated encrypted versioned JSON (AES-256 GCM). PBKDF2-HMAC-SHA1 with 1,300,000 iterations was selected for Android 6 platform availability; it is not raw SHA-1 hashing. Passphrase minimum 12 characters on export. No extraction paths, plaintext temporary vault, or application-defined key file. Backups exclude activity logs. Imported trust pins are explicitly discarded, app prefs remain local. The format is Vesper-specific; no interoperability with Termius ZIP exports is claimed. A new backup format could use an audited Argon2id implementation, migration, and independent security review.

## SSH lifecycle

User initiates connection; a strict HostKeyRepository compares the endpoint's saved key bytes. An unknown key results in a fingerprint confirmation state, not encryption bypass. Acceptance creates the pin through the vault and retries a strict connection. Changed pins cause a terminal failure. A connection is eligible for retry only for transport failures; auth and protocol failures fail closed. Offline state waits. Backoff: 1, 2, 4, 8, 16, 30, 30, 30 seconds with jitter, up to 8 retries, reset after a successful session. No command is automatically resent. The active notification uses a user-initiated foreground service; no automatic restart after process death. Local forwarding is cleared on drop rather than recreated silently.

## UI intent

- Fleet: operational overview, search/filter, host identity/status and connect actions; two-pane details on wide content.
- Sessions: session selector, status, terminal viewport and key rows; same connection opens SFTP, metrics, and local forwarding channels.
- Toolkit: credentials, snippets, groups, trusted host fingerprints and connection-event history.
- Settings: local data protection, portable recovery, locale, accessibility-oriented terminal size, appearance, battery settings.
- Distinct from the reference interface: petroleum/mint palette, three live fleet summary tiles, dedicated operational toolkit, original OS monograms, and Material3 navigation layout.

## Next release milestones (not shipped)

1. Complete supported-device build/instrumentation, Android 17 and Xiaomi tests, accessibility audit, native-language/RTL review, Android Keystore and SSH adversarial tests.
2. Integrate and audit a true VT/xterm-compatible terminal engine, raw key/IME input, ANSI colors, terminfo, text selection and accessibility, reconnect/tmux workflow.
3. SFTP resumable queued transfers, safe atomic writes, checksum verification, conflict dialog, file editor, recursive operations and progress controls.
4. ED25519 interoperability across API levels, hardware-backed SSH identities, biometric vault unlock, jump hosts, agent and multi-factor authentication.
5. Provider APIs, live server metrics and opt-in alerts, container/service dashboards, deployment templates and safe confirmation-based maintenance.
6. Optional encrypted sync or multi-user vault, offline synchronization, explicit permission model, audited backups, export compatibility.

Do not publish to stores or market this as feature parity before completing verification. Android 14+ special-use foreground service requires appropriate Play declaration if the app is distributed there.
