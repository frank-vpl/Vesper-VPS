# Getting started

1. Download the universal APK from the latest GitHub release and verify its SHA-256 checksum.
2. Add a reusable credential in **Toolkit → Credentials**, or connect with a temporary password/key.
3. In **Fleet**, add a host with its hostname or IP, SSH port, user, OS badge and optional group.
4. Tap connect. On first connection, independently verify the displayed SHA-256 host fingerprint before accepting it. A changed known key is blocked.
5. Use **Sessions** to switch between terminal, SFTP files, on-demand Linux metrics and local forwarding. Snippets only insert text; press Send to execute.

Vesper VPS does not discover or scan servers, and it has no account or cloud sync.

New hosts default to username `root`. You may enter an optional saved password while creating or editing a host; it is kept in the encrypted vault and used directly on connect. Long-press a file or folder in SFTP to copy, move or delete it.
