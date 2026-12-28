# Privacy

Vesper VPS has no account, advertisements, analytics, embedded web views or cloud dependency.

- Hosts, credentials, groups, snippets and trusted host keys are stored in an encrypted vault on your device.
- SSH and SFTP traffic goes directly between your device and the servers you configure.
- OS cloud backup is disabled for the app vault.
- Exported backups are encrypted with your backup passphrase; keep that passphrase somewhere safe.
- Activity history is bounded and does not log terminal commands.

- An optional saved host password is stored only as a credential inside the same Android Keystore-encrypted vault; it is never stored in plaintext, logged, or sent anywhere except to the SSH server you connect to.
