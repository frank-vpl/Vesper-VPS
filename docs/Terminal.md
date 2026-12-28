# Vesper terminal

Connect from Fleet or resume a shell from Sessions. The terminal replaces the navigation bar and tablet rail. The default Vesper Dark palette uses a navy background and green text. New installations start at 11 sp. Your existing palette and size stay in effect.

## Controls

| Gesture or control | Result |
| --- | --- |
| Tap the output | Focus the shell and show the Android keyboard |
| Keyboard button | Show or hide the Android keyboard |
| Grid button | Open the extended keyboard. The lower-left button switches between two key sets |
| Swipe across the shortcut strip | Reach arrow keys, Shift+Tab, Alt, Shift, common controls, Return, palette and editor history |
| Ctrl, Alt or Shift | Arm a modifier for the next key. Tap again to cancel |
| Swipe vertically | Read earlier output. Use the down button to follow the live prompt |
| Pinch | Change the terminal text size from 10 to 22 sp |
| Long-press a line | Open a selectable copy of the line |
| Three dots → Find and copy output | Filter a snapshot of scrollback and copy the matching lines |
| Three dots → Full screen | Hide Android system bars. Use Back or Exit full screen to restore them |
| Session name | Switch shells or access Files, Metrics and Tunnels |
| Plus | Open another connection, including a second shell on the same host |
| Left chevron | Return to Fleet and keep the session open |
| Cross | Confirm disconnection of the selected shell and its tunnels |

## Entering commands

Committed keystrokes go directly to the remote PTY. The remote program controls echo. When a server asks for a password, its prompt may stay visually unchanged while you type. The app does not save raw keystrokes to editor history.

The paste button opens a review field. It removes control codes and turns line breaks and tabs into spaces. **Insert** sends the text without Return. **Send** also sends Return. The editor keeps up to 25 unmasked entries in memory while this terminal view is open. Masked entries are excluded. The server may keep its own shell history. Use the up arrow to recall commands from that history.

## Command autocomplete

Type two characters at the end of a visible shell prompt to see up to three recent matches. For example, typing `ap` can offer `apt update` if you previously ran it. Tap a match to fill the rest of the command. Review the line and press Return to run it. Tap the terminal to dismiss the list.

**Settings → Terminal → Command autocomplete** is on by default. When a connected terminal opens, Vesper reads up to 64 KiB from the end of each readable history file via SFTP. Supported paths under the remote home directory include `.bash_history`, `.zsh_history`, `.ash_history`, `.sh_history` and `.local/share/fish/fish_history`. Up to 400 distinct imported commands are kept in memory per open terminal view. Recent commands echoed at the prompt can also appear, including when SFTP is unavailable.

Some shells write their history only on logout. Custom prompt formats, private history paths, alternate screens and hidden input can prevent suggestions. Common credential patterns are filtered, but history can still reveal sensitive text. See [Privacy](../PRIVACY.md).

## Snippets

Tap **{}** to open the panel below the terminal. Search by name or command. Tap a single line to insert it without Return. Multiline snippets open a review field where line breaks become command separators, which may change shell syntax. Use **… → Run** for immediate execution, or **…** to edit or delete. In **Toolkit → Snippets**, tapping a row opens the editor.

## Closing a shell

Type `exit` and press Return, or press Ctrl+D at an empty prompt. When the remote shell ends, Vesper closes that session and shows the remaining shell or Fleet. In a nested shell or interactive program, Ctrl+D goes to that program first. Automatic reconnection remains available after network loss. To leave a session running, use the left chevron instead and resume it from Fleet.

## Scope

The built-in emulator handles common VT cursor and erase operations, scroll regions, alternate screens, application cursor keys, 16 and 256 colors, RGB, bold, underline and inverse video. It ignores remote operating-system commands, including clipboard requests. Advanced terminal queries, mouse reporting, some emoji sequences, text shaping and complex full-screen programs may need further work. Reconnection opens a new shell. Use a server-side multiplexer if you need a persistent process.

## Preview without a server

Open the project in Android Studio and sync Gradle. Open the two previews at the end of SessionScreen.kt in Design or Split mode. They use the production terminal view, session controls and keyboard with sample output. They make no network connection. See [Validation](VALIDATION.md) for the remaining device checks.
