# Vesper terminal

Connect from Fleet or resume a shell from Sessions. The terminal replaces the navigation bar and tablet rail. The default Vesper Dark palette uses a navy background and green text. New installations start at 11 sp. Your existing palette and size stay in effect.

## Controls

| Gesture or control | Result |
| --- | --- |
| Tap the output | Open the keyboard in Edit mode or dismiss a selection |
| Book icon | Enter Read mode for scrolling and copying |
| Pencil icon | Return to Edit mode |
| Keyboard button | Show or hide the Android keyboard |
| Grid button | Open the extended keyboard. The lower-left button switches between two key sets |
| Swipe across the shortcut strip | Reach arrow keys, Shift+Tab, Alt, Shift, common controls, Return, palette and editor history |
| Ctrl, Alt or Shift | Arm a modifier for the next key. Tap again to cancel |
| Swipe vertically | Read earlier output. Use the down button to follow the live prompt |
| Pinch | Change the terminal text size from 10 to 22 sp |
| Long-press text | Select a word. Drag either handle to include more characters or lines |
| Three dots → Find and copy output | Filter a snapshot of scrollback and copy the matching lines |
| Three dots → Full screen | Hide Android system bars. Use Back or Exit full screen to restore them |
| Session name | Switch shells or access Files, Metrics and Tunnels |
| Plus | Open another connection, including a second shell on the same host |
| Left chevron | Return to Fleet and keep the session open |
| Cross | Confirm disconnection of the selected shell and its tunnels |

## Read, select and copy

Edit mode is the default for new sessions. Tap the book on the shortcut strip or choose **Read mode** in the session menu. Scroll, search, jump to the beginning or end, or select the entire retained output. The keyboard stays hidden and interactive terminal writes are blocked. The server continues running. This mode applies to the terminal input only. Other tools such as Files remain available.

Long-press a word in either mode and drag a handle. Hold near an edge to scroll through earlier or later lines. The selected view stays steady as the server sends more output. Choose **Copy** or **Select all**. In Edit mode, **Paste** opens the input review screen. Tap outside the selection or press Back to release it. Tap the pencil to return to Edit mode.

A selection preserves hard line breaks and joins soft wraps. Copy is limited to 200,000 characters, including line breaks. Use a smaller range for larger logs. A keyboard shortcut of Ctrl+C copies highlighted text. With no selection in Edit mode, Ctrl+C still goes to the remote program. In Read mode, Ctrl+A selects the retained output and the arrow and page keys scroll. Zooming or resizing clears a selection.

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

## Server metrics

Tap the session name and choose **Metrics**. Each visit or manual refresh requests one read-only Linux sample on a separate SSH channel. The timestamp shows the last successful refresh in local device time. A failed refresh keeps that reading visible with a retry button.

- The system section uses the server’s OS release file, with a fallback to the kernel name. The detected OS leaves your saved host badge unchanged.
- The CPU ring shows sampled activity over roughly one second. I/O wait and steal time appear separately. Logical CPUs, reported cores, model, vendor, cache and a clock sample reflect the values exposed by the VPS. The clock comes from the first reported frequency.
- Load averages cover 1, 5 and 15 minutes. The task count shows runnable tasks and total tasks.
- Memory usage uses total minus available memory, with a free, buffer and cache estimate on older systems. Disk figures cover the root filesystem. Available capacity can exclude reserved blocks.
- Receive and transmit totals combine non-loopback interfaces. Rates use the measured interval between samples. These totals can include virtual interfaces and can differ from provider billing.

The probe uses a POSIX shell and standard Linux tools and files. It requires no elevated privileges. Unavailable readings show a dash or are omitted. If SSH command execution is disabled, the panel can report a failed refresh while the interactive shell remains available.

## Scope

The built-in emulator handles common VT cursor and erase operations, scroll regions, alternate screens, application cursor keys, 16 and 256 colors, RGB, bold, underline and inverse video. It ignores remote operating-system commands, including clipboard requests. Advanced terminal queries, mouse reporting, some emoji sequences, text shaping and complex full-screen programs may need further work. Reconnection opens a new shell. Use a server-side multiplexer if you need a persistent process.

## Preview without a server

Open the project in Android Studio and sync Gradle. Open the two previews at the end of SessionScreen.kt in Design or Split mode. They use the production terminal view, session controls and keyboard with sample output. The MetricsPanel.kt preview also uses local sample data. These previews make no network connection. See [Validation](VALIDATION.md) for the remaining device checks.
