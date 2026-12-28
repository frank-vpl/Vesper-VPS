# FAQ

## Which APK should I download?
The universal APK. Vesper VPS contains no native libraries, so one APK works on every Android architecture.

## Does Vesper VPS need an account?
No. There is no account, advertisement, analytics or cloud dependency. Hosts and credentials stay in the encrypted on-device vault.

## What happens if a server host key changes?
The connection is blocked. Verify the new fingerprint independently, then update the trusted key in Toolkit if the change is legitimate.

## Is the terminal a full xterm emulator?
Not yet. It is a line-oriented VT-style viewport; advanced curses/TUI programs, alternate screens and mouse reporting are not guaranteed.

## How do backups work?
Export creates a passphrase-protected authenticated ZIP. Restore replaces stored hosts, credentials, groups and snippets, closes sessions and clears trusted keys so they must be verified again.
