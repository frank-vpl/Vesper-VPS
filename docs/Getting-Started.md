# Getting started

1. [Build the source project](Building.md) and install its debug APK to try the terminal update.
2. Add a reusable credential in **Toolkit → Credentials**, or connect with a temporary password/key.
3. In **Fleet**, add a host with its hostname or IP, SSH port, user, OS badge and optional group — search and pick an existing group, type a new group name to create it, or leave it empty. Tapping a group in Toolkit opens Fleet filtered to that group.
4. Tap a server to connect on a phone, or use the connect button on a tablet. The overflow button opens server details. On first connection, independently verify the displayed SHA-256 host fingerprint before accepting it. A changed known key is blocked.
5. Tap the session name at the bottom of the terminal to switch sessions or open Files, Metrics and Tunnels. See the [terminal guide](Terminal.md) for keyboard controls, direct input, snippets and paste review.

Vesper VPS does not discover or scan servers, and it has no account or cloud sync.

New hosts default to username `root`. You may enter an optional saved password while creating or editing a host; it is kept in the encrypted vault and used directly on connect. Long-press a file or folder in SFTP to copy, move, rename or delete it. Rename keeps the item in the same folder and never overwrites an existing name.
