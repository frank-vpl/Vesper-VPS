# FAQ

## Which APK should I download?
The universal APK. Vesper VPS contains no native libraries, so one APK works on every Android architecture.

## Does Vesper VPS need an account?
No. There is no account, advertisement, analytics or cloud dependency. Hosts and credentials stay in the encrypted on-device vault.

## What happens if a server host key changes?
The connection is blocked. Verify the new fingerprint independently, then update the trusted key in Toolkit if the change is legitimate.

## Is the terminal a full xterm emulator?
The [terminal](Terminal.md) implements a VT subset with direct input, colors and alternate screens. Advanced curses applications, terminal queries and mouse reporting may require more work.

## How do backups work?
Export creates a passphrase-protected authenticated ZIP. Restore replaces stored hosts, credentials, groups and snippets, closes sessions and clears trusted keys so they must be verified again.

## Where is my saved password stored?

Only inside the Android Keystore-encrypted vault on your device. It is never stored in plaintext or sent anywhere except to the SSH server you connect to.

## How do I copy, move, rename or delete a remote file?

Long-press the file or folder in SFTP and choose Copy, Move, Rename, Delete or Cancel. Rename is prefilled with the current name, rejects blank names and path separators, and never overwrites an existing file or folder. Uploads and downloads show progress and can be cancelled.

### Why do lists show `*****.89`?

Hide-IP is on by default for privacy. Tap the eye button on the Servers screen or turn it off in Settings. The edit form and the connection always use the real address.
