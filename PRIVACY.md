# Privacy

Vesper VPS has no account, advertisements, analytics, embedded web views or cloud dependency.

- Hosts, credentials, groups, snippets and trusted host keys are stored in an encrypted vault on your device.
- SSH and SFTP traffic goes directly between your device and the servers you configure.
- OS cloud backup is disabled for the app vault.
- Exported backups are encrypted with your backup passphrase; keep that passphrase somewhere safe.
- Selecting terminal text holds a temporary view of the retained output. Copy places your selection on the Android clipboard, which can contain sensitive text. Read mode blocks interactive input while you scroll.
- Metrics reads system details and counters from the selected server on demand. The panel keeps the last successful sample in memory while it is open.
- Activity history is bounded and does not log terminal commands.
- **Settings → Terminal → Command autocomplete** is on by default. When you open a connected terminal, Vesper reads the tail of supported history files over that connection's SFTP channel. Suggestions use these entries and recently submitted commands visible at the prompt. They stay in memory for the current terminal view and are excluded from backups.
- History can contain sensitive text. Vesper skips common credential patterns, but filtering can miss secrets. Turn off autocomplete before opening a session to prevent history reads and suggestions. This setting leaves the server's own history unchanged.
- An optional saved host password is stored only as a credential inside the same Android Keystore-encrypted vault; it is never stored in plaintext, logged, or sent anywhere except to the SSH server you connect to.
