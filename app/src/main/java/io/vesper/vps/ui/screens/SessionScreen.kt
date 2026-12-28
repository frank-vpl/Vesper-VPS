package io.vesper.vps.ui.screens

import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.R
import io.vesper.vps.ssh.CommandHistory
import io.vesper.vps.domain.*
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*
import kotlinx.coroutines.launch

@Composable fun SessionsScreen(
    sessions: List<TerminalSession>, selectedId: String?, vault: Vault, model: VesperViewModel,
    select: (String) -> Unit, openFleet: () -> Unit, reconnect: (Host) -> Unit
) {
    val session = sessions.firstOrNull { it.id == selectedId } ?: sessions.lastOrNull()
    if (session == null) {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            LargeHeading(tr(R.string.sessions))
            EmptyState(Icons.Outlined.Terminal, tr(R.string.no_sessions), tr(R.string.no_sessions_detail)) {
                Button(openFleet) { Text(tr(R.string.fleet)) }
            }
        }
        return
    }
    LaunchedEffect(session.id, selectedId) {
        if (selectedId == null) select(session.id)
    }
    key(session.id) {
        var panel by rememberSaveable { mutableIntStateOf(R.string.terminal) }
        val connected = session.state == ConnectionState.CONNECTED
        LaunchedEffect(connected) { if (!connected) panel = R.string.terminal }
        BackHandler(panel != R.string.terminal) { panel = R.string.terminal }
        if (panel == R.string.terminal || !connected) {
            TerminalPanel(session, sessions, vault, model, select, openFleet, reconnect) { panel = it }
        } else {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ panel = R.string.terminal }) { Icon(Icons.Outlined.KeyboardArrowLeft, tr(R.string.terminal)) }
                        Column(Modifier.weight(1f)) {
                            Text(tr(panel), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(session.host.label(vault.preferences.hideIp), color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        StatusPill(session.state)
                    }
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.weight(1f)) {
                        when (panel) {
                            R.string.files -> SftpPanel(session.id, model)
                            R.string.metrics -> MetricsPanel(session.id, model)
                            R.string.tunnels -> TunnelsPanel(session, model)
                        }
                    }
                }
            }
        }
    }
}

private enum class Popup { MENU, SESSIONS, NEW, CLOSE, COPY, CLEAR, EDIT, RECENT, SNIPPETS, COLORS }

@Composable private fun TerminalPanel(
    session: TerminalSession, sessions: List<TerminalSession>, vault: Vault, model: VesperViewModel,
    select: (String) -> Unit, fleet: () -> Unit, connect: (Host) -> Unit, panel: (Int) -> Unit
) {
    val preferences = vault.preferences
    val theme = preferences.palette
    val connected = session.state == ConnectionState.CONNECTED
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val window = LocalActivity.current?.window
    var fullScreen by rememberSaveable { mutableStateOf(false) }
    val immersive = fullScreen
    DisposableEffect(window, immersive) {
        val bars = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val previous = bars?.systemBarsBehavior
        if (immersive && bars != null) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (immersive && bars != null) {
                bars.show(WindowInsetsCompat.Type.systemBars())
                if (previous != null) bars.systemBarsBehavior = previous
            }
        }
    }
    val feed = remember(session.id) { model.ssh.terminal(session.id) } ?: return
    val surface = remember(context, feed) { TerminalSurface(context, feed.buffer) }
    var reading by remember(feed) { mutableStateOf(feed.reading) }
    var selection by remember(surface) { mutableStateOf<SelectionPosition?>(null) }
    val clipboard = LocalClipboardManager.current
    var extra by remember { mutableStateOf(false) }
    var following by remember { mutableStateOf(true) }
    var popup by remember { mutableStateOf<Popup?>(null) }
    var input by remember { mutableStateOf("") }
    var mask by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(popup, feed) {
        if (popup == Popup.COPY && output == null) {
            output = withContext(Dispatchers.Default) { feed.buffer.snapshot() }
        }
    }
    var modifiers by remember { mutableStateOf(emptySet<String>()) }
    val history = remember { mutableStateListOf<String>() }
    val ime = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val label = session.host.label(preferences.hideIp)
    val snippets = vault.snippets
    var editingSnippet by remember { mutableStateOf<Snippet?>(null) }
    var deletingSnippet by remember { mutableStateOf<Snippet?>(null) }
    val completionEnabled = connected && preferences.autocomplete
    var candidates by remember(feed, completionEnabled) { mutableStateOf<CommandHistory?>(null) }
    val recent = remember(feed, completionEnabled) { CommandHistory() }
    var matches by remember(feed, completionEnabled) { mutableStateOf<Matches?>(null) }
    var typing by remember(feed, completionEnabled) { mutableStateOf(false) }
    LaunchedEffect(feed, completionEnabled) {
        if (completionEnabled) candidates = model.ssh.commandHistory(session.id)
    }
    DisposableEffect(feed, completionEnabled) {
        onDispose { candidates?.clear(); recent.clear() }
    }
    val canSuggest = completionEnabled && !reading && selection == null && following && popup == null && !extra && typing &&
        editingSnippet == null && deletingSnippet == null
    LaunchedEffect(feed, owner, canSuggest, candidates) {
        matches = null
        if (!canSuggest) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            feed.changes.collect {
                delay(35L)
                val prompt = feed.buffer.prompt()
                val options = if (prompt == null) emptyList() else
                    (recent.suggest(prompt.prefix) + candidates?.suggest(prompt.prefix).orEmpty()).distinct().take(3)
                matches = if (prompt != null && options.isNotEmpty()) Matches(prompt, options) else null
            }
        }
    }
    LaunchedEffect(feed, owner, preferences.lowPower, selection != null) {
        // During selection the surface draws pinned rows and invalidates itself on gestures.
        if (selection != null) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            feed.changes.collect {
                surface.postInvalidateOnAnimation()
                delay(if (preferences.lowPower) 100L else 16L)
            }
        }
    }
    LaunchedEffect(connected) {
        if (!connected) { extra = false; modifiers = emptySet(); if (popup == Popup.SNIPPETS) popup = null }
    }
    BackHandler(immersive && !extra && popup == null) { fullScreen = false }
    fun changeMode(read: Boolean) {
        feed.reading = read
        reading = read
        surface.clearSelection()
        surface.hideIme()
        typing = false
        matches = null
        modifiers = emptySet()
        extra = false
        popup = null
    }
    BackHandler(reading && popup == null) { changeMode(false) }
    BackHandler(extra && popup == null) { extra = false }
    BackHandler(matches != null && canSuggest) { matches = null; typing = false }
    BackHandler(selection != null) { surface.clearSelection() }
    fun showPopup(value: Popup) {
        surface.clearSelection()
        if (reading && value in setOf(Popup.EDIT, Popup.RECENT, Popup.SNIPPETS, Popup.CLEAR)) return
        typing = false
        if (ime) surface.hideIme()
        if (value == Popup.SNIPPETS) extra = false
        popup = value
    }
    fun dismiss() { popup = null }
    fun closeSnippets() {
        surface.hideIme()
        dismiss()
        surface.post { if (surface.isAttachedToWindow) surface.requestFocus() }
    }
    BackHandler(popup == Popup.SNIPPETS) { closeSnippets() }
    fun review(value: String) {
        if (reading) return
        if (value.length > 32768) {
            model.report(R.string.input_too_long)
            return
        }
        input = value.filterNot { it.isISOControl() && it !in "\r\n\t" }
            .replace(Regex("[\\r\\n\\t]+"), " ")
        mask = false
        showPopup(Popup.EDIT)
    }
    fun send(text: String, direct: Boolean = false) {
        if (!connected || reading || selection != null || text.isEmpty()) return
        matches = null
        if (completionEnabled && direct && text == "\r") {
            feed.buffer.prompt()?.let { recent.add(it.prefix) }
        }
        typing = completionEnabled && direct && (text == "\u007f" || text.none(Char::isISOControl))
        surface.follow()
        model.send(session.id, text)
    }
    fun stroke(key: String, ctrl: Boolean = false, alt: Boolean = false, shift: Boolean = false) {
        if (key == "Ctrl" || key == "Alt" || key == "Shift") {
            modifiers = if (key in modifiers) modifiers - key else modifiers + key
        } else {
            send(TerminalKeys.sequence(key, ctrl || "Ctrl" in modifiers, alt || "Alt" in modifiers,
                shift || "Shift" in modifiers, feed.buffer.applicationKeys()), direct = true)
            modifiers = emptySet()
        }
    }
    fun androidKeyboard() {
        surface.clearSelection()
        if (reading) { changeMode(false); return }
        extra = false
        if (popup == Popup.SNIPPETS) { dismiss(); surface.showIme() }
        else if (ime) surface.hideIme() else surface.showIme()
    }
    fun copy(value: String) {
        clipboard.setText(AnnotatedString(value))
        model.report(R.string.output_copied)
        dismiss()
    }
    fun copySelection() {
        val value = surface.selectedText()
        when {
            value == null -> model.report(R.string.output_too_long)
            value.isEmpty() -> model.report(R.string.no_items)
            else -> { surface.clearSelection(); copy(value) }
        }
    }
    fun paste() {
        if (reading) return
        val value = clipboard.getText()?.text
        if (!value.isNullOrEmpty()) review(value) else model.report(R.string.no_items)
    }
    fun submit(enter: Boolean) {
        if (!mask && input.isNotBlank()) {
            history.remove(input)
            history.add(0, input)
            if (history.size > 25) history.removeAt(history.lastIndex)
        }
        send(input + if (enter) "\r" else "")
        input = ""; mask = false; dismiss()
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(theme.background))) {
        val compact = maxHeight < 220.dp
        val available = (maxHeight - if (compact) 46.dp else 58.dp).coerceAtLeast(0.dp)
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(factory = { surface }, modifier = Modifier.fillMaxSize(), update = { view ->
                    view.onKey = { key, ctrl, alt, shift -> stroke(key, ctrl, alt, shift) }
                    view.onCommit = { text ->
                        if (text.length == 1 && modifiers.isNotEmpty()) stroke(text)
                        else { modifiers = emptySet(); send(text, direct = true) }
                    }
                    view.onReview = { review(it) }
                    view.onTap = { typing = false; extra = false; dismiss(); surface.showIme() }
                    view.onFont = { size -> if (size != preferences.fontSize) model.preferences { it.copy(fontSize = size) } }
                    view.onSize = { width, height -> model.ssh.resize(session.id, width, height) }
                    view.onCopySelection = { copySelection() }
                    view.onSelection = { position ->
                        selection = position
                        if (position != null) { typing = false; modifiers = emptySet() }
                    }
                    view.onFollow = { following = it }
                    view.configure(theme, preferences.fontSize, connected, reading)
                })
                selection?.let { position ->
                    SelectionActions(position, theme, copy = { copySelection() },
                        paste = if (reading || !connected) null else ({ surface.clearSelection(); paste() }),
                        selectAll = { surface.selectAll() }, close = { surface.clearSelection() })
                }
                if (canSuggest) matches?.let { result ->
                    CommandSuggestions(result, surface, theme) { command ->
                        typing = false
                        matches = null
                        val suffix = command.removePrefix(result.prompt.prefix)
                        if (suffix.isNotEmpty() && result.prompt.same(feed.buffer.prompt())) {
                            model.send(session.id, suffix, result.prompt)
                        }
                    }
                }
                if (!following && selection == null && (!reading || compact)) {
                    FilledTonalIconButton({ surface.follow() }, Modifier.align(Alignment.BottomEnd).padding(10.dp)) {
                        Icon(Icons.Outlined.VerticalAlignBottom, tr(R.string.follow))
                    }
                }
                if (!connected) ConnectionBanner(session, Modifier.align(Alignment.Center), theme) {
                    model.ssh.close(session.id)
                    connect(if (session.failure == Failure.AUTHENTICATION) session.host.copy(credentialId = null) else session.host)
                }
            }
            Ltr {
                SessionDock(session, label, sessions.size, theme, compact, ime,
                    back = { surface.hideIme(); fleet() }, switch = { showPopup(Popup.SESSIONS) },
                    close = { showPopup(Popup.CLOSE) }, add = { showPopup(Popup.NEW) },
                    keyboard = { androidKeyboard() }, reading = reading)
                if (reading) {
                    if (!compact) ReadingTools(theme, edit = { changeMode(false) },
                        search = { output = null; showPopup(Popup.COPY) }, selectAll = { surface.selectAll() },
                        top = { surface.scrollToStart() }, bottom = { surface.follow() })
                } else if (popup == Popup.SNIPPETS) {
                    val deckHeight = if (ime) (available * .74f).coerceAtMost(305.dp)
                        else (available * .51f).coerceAtMost(345.dp)
                    SnippetDeck(snippets, theme, Modifier.height(deckHeight),
                        pick = { snippet ->
                            val command = snippet.command.trimEnd()
                            if (command.any(Char::isISOControl)) {
                                review(command.replace(Regex("\\s*\\n\\s*"), "; "))
                            } else if (connected) {
                                closeSnippets()
                                send(command)
                            }
                        },
                        edit = { editingSnippet = it }, delete = { deletingSnippet = it },
                        run = { if (connected) { closeSnippets(); send(it.command.trimEnd() + "\r") } },
                        keys = { closeSnippets(); extra = true }, history = { showPopup(Popup.RECENT) },
                        colors = { showPopup(Popup.COLORS) }, close = { closeSnippets() })
                } else if (!compact || extra) {
                    TerminalKeyboard(theme, extra, connected && selection == null, modifiers,
                        Modifier.heightIn(max = if (extra) available * .62f else 50.dp),
                        key = { stroke(it) }, toggle = {
                            surface.clearSelection()
                            if (!extra) surface.hideIme()
                            extra = !extra
                        }, snippets = { showPopup(Popup.SNIPPETS) }, history = { showPopup(Popup.RECENT) },
                        themes = { showPopup(Popup.COLORS) }, paste = { paste() }, tools = { showPopup(Popup.MENU) },
                        read = { changeMode(true) })
                }
            }
        }
    }

    when (popup) {
        Popup.CLOSE -> ConfirmDialog(tr(R.string.disconnect), tr(R.string.close_session) + "\n" + label,
            { dismiss() }, {
                model.ssh.close(session.id)
                val next = sessions.lastOrNull { it.id != session.id }
                if (next != null) select(next.id) else fleet()
            }, tr(R.string.disconnect))
        Popup.CLEAR -> ConfirmDialog(tr(R.string.clear), tr(R.string.clear_output), { dismiss() },
            { model.ssh.clear(session.id); surface.follow() }, tr(R.string.clear))
        Popup.NEW -> HostPicker(vault, session.host, { dismiss() }, { dismiss(); fleet() }) {
            dismiss(); connect(it)
        }
        Popup.SESSIONS, Popup.MENU -> SessionMenu(session, sessions, preferences, popup == Popup.SESSIONS,
            dismiss = { dismiss() }, select = { dismiss(); select(it) }, showPopup = { value ->
                when (value) {
                    Popup.COPY -> { output = null; showPopup(value) }
                    Popup.EDIT -> review("")
                    else -> showPopup(value)
                }
            }, panel = { dismiss(); panel(it) }, font = { change ->
                model.preferences { it.copy(fontSize = (it.fontSize + change).coerceIn(10,22)) }
            }, paste = { paste() }, keys = { dismiss(); surface.hideIme(); extra = !extra },
            reading = reading, toggleMode = { changeMode(!reading) },
            immersive = immersive, toggleScreen = { dismiss(); fullScreen = !fullScreen })
        Popup.COPY -> output?.let { text ->
            OutputDialog(text, { output = null; dismiss() }) { copy(it); output = null }
        }
        Popup.EDIT -> AlertDialog(onDismissRequest = { input = ""; dismiss() },
            title = { Text(tr(R.string.command)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Ltr {
                    OutlinedTextField(input, { input = it.filterNot(Char::isISOControl).take(32768) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        visualTransformation = if (mask) PasswordVisualTransformation() else VisualTransformation.None,
                        trailingIcon = { IconButton({ mask = !mask }) {
                            Icon(if (mask) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, tr(R.string.secret_input))
                        } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done,
                            keyboardType = if (mask) KeyboardType.Password else KeyboardType.Text),
                        keyboardActions = KeyboardActions(onDone = { if (connected) submit(false) }))
                }
                Text(tr(R.string.review_input), style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { Button({ submit(true) }, enabled = connected && input.isNotEmpty()) { Text(tr(R.string.send)) } },
            dismissButton = { TextButton({ submit(false) }, enabled = connected && input.isNotEmpty()) { Text(tr(R.string.insert)) } })
        Popup.COLORS -> TerminalThemeDialog(theme, { dismiss() }) { selected ->
            model.preferences { it.copy(palette = selected) }
        }
        Popup.RECENT -> AlertDialog(onDismissRequest = { dismiss() }, title = { Text(tr(R.string.recent)) },
            text = { Column(Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("↑", "↓").forEach { arrow ->
                        OutlinedButton({ stroke(arrow); dismiss() }, enabled = connected, modifier = Modifier.weight(1f)) {
                            Text(arrow, fontSize = 20.sp)
                        }
                    }
                }
                if (history.isEmpty()) Text(tr(R.string.editor_history), style = MaterialTheme.typography.bodyMedium)
                history.forEach { command -> TextButton({ review(command) }) { Text(command, maxLines = 2) } }
            } }, confirmButton = { TextButton({ dismiss() }) { Text(tr(R.string.close)) } },
            dismissButton = { TextButton({ history.clear(); dismiss() }) { Text(tr(R.string.clear)) } })
        else -> Unit
    }
    editingSnippet?.let { snippet ->
        SnippetEditor(snippet, { editingSnippet = null }) { saved -> model.saveSnippet(saved); editingSnippet = null }
    }
    deletingSnippet?.let { snippet ->
        ConfirmDialog(tr(R.string.delete), tr(R.string.delete_warning), { deletingSnippet = null },
            { model.deleteSnippet(snippet.id) }, tr(R.string.delete))
    }
}

@Composable private fun SessionDock(
    session: TerminalSession, label: String, count: Int, theme: TerminalPalette, compact: Boolean, ime: Boolean,
    back: () -> Unit, switch: () -> Unit, close: () -> Unit, add: () -> Unit, keyboard: () -> Unit,
    reading: Boolean = false
) {
    val accent = Color(theme.accent)
    val bg = lerp(Color(theme.surface), if (theme.isLight) Color.Black else Color.White, .075f)
    val shape = RoundedCornerShape(13.dp)
    val size = if (compact) 38.dp else 42.dp
    @Composable fun DockButton(symbol: ImageVector, title: Int, enabled: Boolean = true, action: () -> Unit) {
        Box(Modifier.size(size).clip(shape).background(bg).clickable(enabled = enabled, onClick = action),
            contentAlignment = Alignment.Center) {
            Icon(symbol, tr(title), tint = if (enabled) accent else Color(theme.muted), modifier = Modifier.size(23.dp))
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        DockButton(Icons.Outlined.KeyboardArrowLeft, R.string.fleet, action = back)
        Row(Modifier.weight(1f).height(size).clip(shape)
            .background(lerp(Color(theme.background), accent, .15f)), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).fillMaxHeight().clickable(onClickLabel = tr(R.string.sessions), onClick = switch)
                .padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (count > 1) Text(count.toString(), color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                else Icon(if (session.host.os == Os.UBUNTU) Icons.Outlined.DonutLarge else Icons.Outlined.Terminal,
                    tr(R.string.sessions), tint = accent, modifier = Modifier.size(17.dp))
                Text(session.host.user + "@" + label, color = accent, fontWeight = FontWeight.Medium, fontSize = 14.sp,
                    overflow = TextOverflow.Ellipsis, maxLines = 1, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandLess, null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Box(Modifier.size(size).clickable(onClick = close), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Close, tr(R.string.disconnect), tint = accent, modifier = Modifier.size(19.dp))
            }
        }
        DockButton(Icons.Outlined.Add, R.string.new_session, action = add)
        DockButton(if (reading) Icons.Outlined.Edit else if (ime) Icons.Outlined.KeyboardHide else Icons.Outlined.Keyboard,
            if (reading) R.string.edit_mode else R.string.keyboard,
            session.state == ConnectionState.CONNECTED, keyboard)
    }
}

@Composable private fun ConnectionBanner(
    session: TerminalSession, modifier: Modifier, theme: TerminalPalette, retry: () -> Unit
) {
    val failed = session.state == ConnectionState.ERROR || session.state == ConnectionState.CLOSED
    val accent = Color(theme.accent)
    Column(modifier.padding(12.dp).clip(RoundedCornerShape(18.dp)).background(Color(theme.surface))
        .verticalScroll(rememberScrollState()).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!failed) CircularProgressIndicator(Modifier.size(24.dp), color = accent, strokeWidth = 2.dp)
        Text(stateLabel(session.state), fontWeight = FontWeight.Bold, color = Color(theme.foreground))
        if (failed) {
            val message = when (session.failure) {
                Failure.AUTHENTICATION -> R.string.auth_failed
                Failure.HOST_CHANGED -> R.string.host_changed
                Failure.PROTOCOL -> R.string.protocol_failed
                Failure.NETWORK -> R.string.network_failed
                else -> null
            }
            if (message != null) Text(tr(message), color = Color(theme.foreground), style = MaterialTheme.typography.bodyMedium)
            Button(retry) { Text(tr(R.string.retry)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SessionMenu(
    current: TerminalSession, sessions: List<TerminalSession>, prefs: Preferences, sessionsFirst: Boolean,
    dismiss: () -> Unit, select: (String) -> Unit, showPopup: (Popup) -> Unit, panel: (Int) -> Unit,
    font: (Int) -> Unit, paste: () -> Unit, keys: () -> Unit,
    reading: Boolean, toggleMode: () -> Unit, immersive: Boolean, toggleScreen: () -> Unit
) {
    val active = current.state == ConnectionState.CONNECTED
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                SectionHeading(tr(if (sessionsFirst) R.string.sessions else R.string.terminal)) {
                    FilledTonalIconButton({ showPopup(Popup.NEW) }) { Icon(Icons.Outlined.Add, tr(R.string.new_session)) }
                }
            }
            if (sessionsFirst) {
                items(sessions, key = { it.id }) { session ->
                    val selected = session.id == current.id
                    Surface(onClick = { select(session.id) }, shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OsIcon(session.host.os, 36.dp)
                            Column(Modifier.weight(1f)) {
                                Text(session.host.label(prefs.hideIp), fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Ltr { Text(session.host.displayAddress(prefs.hideIp), style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                            if (selected) Icon(Icons.Outlined.Check, tr(R.string.terminal), tint = MaterialTheme.colorScheme.primary)
                            else StatusPill(session.state)
                        }
                    }
                }
                item { HorizontalDivider(Modifier.padding(vertical = 5.dp)) }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.files to Icons.Outlined.Folder, R.string.metrics to Icons.Outlined.ShowChart,
                        R.string.tunnels to Icons.Outlined.AltRoute).forEach { (title, icon) ->
                        Surface(onClick = { panel(title) }, enabled = active, modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(vertical = 13.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(icon, null, tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                                Text(tr(title), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(R.string.font_size), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    IconButton({ font(-1) }, enabled = prefs.fontSize > 10) { Icon(Icons.Outlined.Remove, "−") }
                    Text(prefs.fontSize.toString(), style = MaterialTheme.typography.titleMedium)
                    IconButton({ font(1) }, enabled = prefs.fontSize < 22) { Icon(Icons.Outlined.Add, "+") }
                }
            }
            item {
                @Composable fun Action(icon: ImageVector, title: Int, enabled: Boolean = true, action: () -> Unit) {
                    DropdownMenuItem(text = { Text(tr(title)) }, leadingIcon = { Icon(icon, null) },
                        enabled = enabled, onClick = action, contentPadding = PaddingValues(horizontal = 8.dp))
                }
                if (!sessionsFirst) Action(Icons.Outlined.Layers, R.string.sessions) { showPopup(Popup.SESSIONS) }
                Action(if (immersive) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                    if (immersive) R.string.exit_fullscreen else R.string.fullscreen, action = toggleScreen)
                Action(if (reading) Icons.Outlined.Edit else Icons.Outlined.MenuBook,
                    if (reading) R.string.edit_mode else R.string.read_mode, active, toggleMode)
                if (!reading) Action(Icons.Outlined.GridView, R.string.extra_keyboard, active, keys)
                if (!reading) Action(Icons.Outlined.Edit, R.string.command, active) { showPopup(Popup.EDIT) }
                if (!reading) Action(Icons.Outlined.ContentPaste, R.string.paste, active, paste)
                Action(Icons.Outlined.Search, R.string.find_output) { showPopup(Popup.COPY) }
                if (!reading) Action(Icons.Outlined.Code, R.string.snippets) { showPopup(Popup.SNIPPETS) }
                if (!reading) Action(Icons.Outlined.History, R.string.recent) { showPopup(Popup.RECENT) }
                Action(Icons.Outlined.Palette, R.string.terminal_theme) { showPopup(Popup.COLORS) }
                if (!reading) Action(Icons.Outlined.DeleteSweep, R.string.clear) { showPopup(Popup.CLEAR) }
                Action(Icons.Outlined.Close, R.string.disconnect) { showPopup(Popup.CLOSE) }
            }
        }
    }
}

@Composable private fun HostPicker(
    vault: Vault, current: Host, dismiss: () -> Unit, fleet: () -> Unit, connect: (Host) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val hosts = remember(query, vault.hosts, current) {
        (listOf(current) + vault.hosts.sortedByDescending { it.lastUsed }).distinctBy { it.id }.filter {
            it.name.contains(query, true) || it.address.contains(query, true) || it.group.contains(query, true)
        }
    }
    AlertDialog(onDismissRequest = dismiss, title = { Text(tr(R.string.new_session)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(query, { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(tr(R.string.search_hosts), maxLines = 1) }, leadingIcon = { Icon(Icons.Outlined.Search, null) })
            LazyColumn(Modifier.heightIn(max = 350.dp)) {
                items(hosts, key = { it.id }) { host ->
                    Row(Modifier.fillMaxWidth().clickable { connect(host) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OsIcon(host.os, 38.dp)
                        Column(Modifier.weight(1f)) {
                            Text(host.label(vault.preferences.hideIp), fontWeight = FontWeight.SemiBold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Ltr { Text(host.displayAddress(vault.preferences.hideIp), style = MaterialTheme.typography.bodySmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                        Icon(Icons.Outlined.Add, tr(R.string.new_session))
                    }
                }
                if (hosts.isEmpty()) item { Text(tr(R.string.no_results)) }
            }
        }
    }, confirmButton = { TextButton(fleet) { Text(tr(R.string.fleet)) } },
        dismissButton = { TextButton(dismiss) { Text(tr(R.string.cancel)) } })
}

@Composable private fun OutputDialog(text: String, dismiss: () -> Unit, copy: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val lines = remember(text) { text.lines() }
    val matches = remember(lines, query) { if (query.isBlank()) lines else lines.filter { it.contains(query, true) } }
    val tooLong = remember(matches) { matches.sumOf { it.length + 1 } > 200000 }
    AlertDialog(onDismissRequest = dismiss, title = { Text(tr(R.string.find_output)) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) }, trailingIcon = { Text(matches.size.toString()) })
            Ltr {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(matches) { line ->
                        SelectionContainer {
                            Text(line.ifEmpty { " " }, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (tooLong) Text(tr(R.string.output_too_long), style = MaterialTheme.typography.bodySmall)
        }
    }, confirmButton = { Button({ copy(matches.joinToString("\n")) },
            enabled = matches.isNotEmpty() && !tooLong) { Text(tr(R.string.copy_output)) } },
        dismissButton = { TextButton(dismiss) { Text(tr(R.string.close)) } })
}

@Composable fun TrustDialog(session: TerminalSession, model: VesperViewModel) {
    val request = session.trust ?: return
    AlertDialog(onDismissRequest = { model.ssh.decideTrust(session.id, false) }, icon = { Icon(Icons.Outlined.Shield, null) },
        title = { Text(tr(R.string.trust_title)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr(R.string.trust_detail))
            Ltr { SelectionContainer { Text(request.endpoint + "\n" + request.fingerprint, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium) } }
        } },
        confirmButton = { Button(onClick = { model.ssh.decideTrust(session.id, true) }) { Text(tr(R.string.trust)) } },
        dismissButton = { TextButton(onClick = { model.ssh.decideTrust(session.id, false) }) { Text(tr(R.string.reject)) } })
}

@Composable private fun TunnelsPanel(session: TerminalSession, model: VesperViewModel) {
    var local by remember { mutableStateOf("8080") }
    var remote by remember { mutableStateOf("127.0.0.1") }
    var port by remember { mutableStateOf("80") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(4.dp, 8.dp)) {
        item { Text(tr(R.string.tunnel_detail), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item {
            Ltr { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(local, { local = it.filter(Char::isDigit).take(5) }, label = { Text(tr(R.string.local_port)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(remote, { remote = it }, label = { Text(tr(R.string.remote_host)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text(tr(R.string.remote_port)) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            } }
        }
        item { Button(onClick = {
            busy = true; scope.launch {
                try { model.ssh.addForward(session.id, local.toInt(), remote.trim(), port.toInt()); model.report(R.string.success) }
                catch (_: Exception) { model.report(R.string.operation_failed) } finally { busy = false }
            }
        }, enabled = !busy && (local.toIntOrNull() ?: 0) in 1024..65535 && (port.toIntOrNull() ?: 0) in 1..65535 && remote.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(tr(R.string.add_tunnel)) } }
        items(session.forwards, key = { it.localPort }) { forward ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                ListLine(Icons.Outlined.AltRoute, "127.0.0.1:${forward.localPort}", "${forward.remoteHost}:${forward.remotePort}") {
                    IconButton(onClick = { scope.launch { try { model.ssh.removeForward(session.id, forward.localPort) } catch (_: Exception) { model.report(R.string.operation_failed) } } }) {
                        Icon(Icons.Outlined.Close, tr(R.string.remove))
                    }
                }
            }
        }
    }
}

// Both Android Studio previews use the production view and controls with offline sample data.
@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 740, showBackground = true)
@Composable private fun CompactTerminalPreview() = TerminalPreview(false)

@androidx.compose.ui.tooling.preview.Preview(widthDp = 360, heightDp = 740, showBackground = true)
@Composable private fun ExpandedTerminalPreview() = TerminalPreview(true)

@Composable private fun TerminalPreview(expanded: Boolean) {
    val theme = TerminalPalette.VESPER_DARK
    val host = remember { Host(name = "northstar", address = "northstar.example.invalid", os = Os.UBUNTU) }
    val session = remember { TerminalSession("preview", host, ConnectionState.CONNECTED) }
    val buffer = remember {
        io.vesper.vps.ssh.TerminalBuffer().apply {
            resize(51, 40)
            append("Welcome to Ubuntu 24.04 LTS (GNU/Linux x86_64)\r\n\r\n")
            append("  System information\r\n\r\n")
            append("  System load:  0.21      Processes:  137\r\n")
            append("  Disk usage:   12%       Users:      1\r\n")
            append("  Memory usage: 36%       Swap:       0%\r\n\r\n")
            append("Last login: Mon Dec 28 00:25:19 UTC\r\n")
            append("root@northstar:~# uptime -p\r\n")
            append("up 3 days, 17 hours, 4 minutes\r\n")
            append("root@northstar:~# ")
        }
    }
    VesperTheme(Appearance.DARK) {
        Column(Modifier.fillMaxSize().background(Color(theme.background))) {
            AndroidView(factory = { TerminalSurface(it, buffer) }, modifier = Modifier.fillMaxWidth().weight(1f),
                update = { it.configure(theme, Preferences().fontSize, true) })
            SessionDock(session, host.name, 1, theme, false, false, {}, {}, {}, {}, {})
            TerminalKeyboard(theme, expanded, true, emptySet(), Modifier.heightIn(max = 400.dp),
                {}, {}, {}, {}, {}, {}, {}, {})
        }
    }
}
