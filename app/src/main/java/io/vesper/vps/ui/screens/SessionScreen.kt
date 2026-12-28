package io.vesper.vps.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.vesper.vps.R
import io.vesper.vps.domain.*
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*
import kotlinx.coroutines.launch

@Composable fun SessionsScreen(sessions: List<TerminalSession>, selectedId: String?, vault: Vault, model: VesperViewModel,
    select: (String) -> Unit, openFleet: () -> Unit, reconnect: (Host) -> Unit) {
    var panel by rememberSaveable(selectedId) { mutableStateOf("terminal") }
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
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr(R.string.sessions), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            FilledTonalIconButton(openFleet) { Icon(Icons.Outlined.Add, tr(R.string.connect)) }
            IconButton(onClick = { model.ssh.close(session.id) }) { Icon(Icons.Outlined.Close, tr(R.string.disconnect)) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(sessions, key = { it.id }) { s ->
                FilterChip(s.id == session.id, { select(s.id) }, { Text(s.host.name, maxLines = 1) },
                    leadingIcon = { OsIcon(s.host.os, 23.dp) })
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(session.host.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Ltr { Text(session.host.displayAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            StatusPill(session.state)
        }
        val connected = session.state == ConnectionState.CONNECTED
        if (session.state == ConnectionState.ERROR || session.state == ConnectionState.CLOSED) {
            val message = when (session.failure) {
                Failure.AUTHENTICATION -> R.string.auth_failed
                Failure.HOST_CHANGED -> R.string.host_changed
                Failure.PROTOCOL -> R.string.protocol_failed
                Failure.NETWORK -> R.string.network_failed
                else -> R.string.closed
            }
            InfoCard(Icons.Outlined.Info, tr(R.string.status), tr(message)) {
                TextButton(onClick = { reconnect(session.host); model.ssh.close(session.id) }) { Text(tr(R.string.retry)) }
            }
        }
        val panels = listOf("terminal" to R.string.terminal, "files" to R.string.files, "metrics" to R.string.metrics, "tunnels" to R.string.tunnels)
        ScrollableTabRow(selectedTabIndex = panels.indexOfFirst { it.first == panel }.coerceAtLeast(0), edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.background, divider = {}) {
            panels.forEach { (key, label) -> Tab(selected = panel == key, onClick = { panel = key }, enabled = key == "terminal" || connected,
                text = { Text(tr(label), maxLines = 1) }) }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (panel == "terminal" || !connected) {
                TerminalPanel(session, vault.preferences, vault.snippets, model)
            } else when (panel) {
                "files" -> SftpPanel(session.id, model)
                "metrics" -> MetricsPanel(session.id, model)
                "tunnels" -> TunnelsPanel(session, model)
            }
        }
    }
}

@Composable private fun TerminalPanel(session: TerminalSession, preferences: Preferences, snippets: List<Snippet>, model: VesperViewModel) {
    var input by remember(session.id) { mutableStateOf("") }
    var secretInput by remember(session.id) { mutableStateOf(false) }
    var follow by rememberSaveable(session.id) { mutableStateOf(true) }
    var showSnippets by remember { mutableStateOf(false) }
    var showKeys by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    val history = remember(session.id) { mutableStateListOf<String>() }
    val (terminalBackground, terminalForeground) = when (preferences.palette) {
        TerminalPalette.MINT -> Color(0xFF0A1112) to Color(0xFFB2F3D0)
        TerminalPalette.AMBER -> Color(0xFF1D1710) to Color(0xFFFFCF85)
        TerminalPalette.ICE -> Color(0xFF101A2D) to Color(0xFFC1DFFF)
        TerminalPalette.PAPER -> Color(0xFFF4F2E9) to Color(0xFF263D36)
    }
    val connected = session.state == ConnectionState.CONNECTED
    val output = remember(session.text, preferences.lowPower) {
        session.text.takeLast(if (preferences.lowPower) 35_000 else 100_000).split('\n')
    }
    val listState = rememberLazyListState()
    LaunchedEffect(output, follow) { if (follow && output.isNotEmpty()) listState.scrollToItem(output.lastIndex) }
    fun send() {
        if (connected) {
            if (!secretInput && input.isNotBlank()) {
                history.remove(input); history.add(0, input)
                while (history.size > 25) history.removeAt(history.lastIndex)
            }
            model.send(session.id, input + "\n"); input = ""
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Surface(color = terminalBackground, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth().weight(1f)) {
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(terminalForeground)
                    Spacer(Modifier.width(6.dp))
                    Text("SSH / UTF-8", color = terminalForeground.copy(alpha = .8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { follow = !follow }) { Text(if (follow) "✓ " + tr(R.string.follow) else tr(R.string.follow), color = terminalForeground, style = MaterialTheme.typography.labelSmall) }
                    IconButton(onClick = { model.ssh.clear(session.id) }) { Icon(Icons.Outlined.DeleteSweep, tr(R.string.clear), tint = terminalForeground) }
                }
                Ltr {
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                        val cols = (maxWidth.value / (preferences.fontSize * .65f)).toInt()
                        val rows = (maxHeight.value / (preferences.fontSize * 1.65f)).toInt()
                        LaunchedEffect(session.id, connected, cols, rows) { if (connected) model.ssh.resize(session.id, cols, rows) }
                        LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                            items(output.size) { i ->
                                SelectionContainer {
                                    Text(output[i], color = terminalForeground, fontFamily = FontFamily.Monospace,
                                        fontSize = preferences.fontSize.sp, lineHeight = (preferences.fontSize * 1.4f).sp)
                                }
                            }
                        }
                    }
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            item { AssistChip(onClick = { showKeys = !showKeys }, label = { Text("⌨") }) }
            item { AssistChip(onClick = { showHistory = true }, label = { Text(tr(R.string.recent)) }, leadingIcon = { Icon(Icons.Outlined.History, null, Modifier.size(16.dp)) }) }
            item { AssistChip(onClick = { showSnippets = true }, label = { Text(tr(R.string.snippets)) }, leadingIcon = { Icon(Icons.Outlined.Code, null, Modifier.size(16.dp)) }) }
            val keys = listOf("Esc" to "\u001b", "Tab" to "\t", "Ctrl+C" to "\u0003", "Ctrl+D" to "\u0004", "↑" to "\u001b[A", "↓" to "\u001b[B", "←" to "\u001b[D", "→" to "\u001b[C")
            items(keys) { (label, value) -> AssistChip(onClick = { model.send(session.id, value) }, enabled = connected, label = { Text(label) }) }
        }
        if (showKeys) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(listOf("Home" to "\u001b[H", "End" to "\u001b[F", "PgUp" to "\u001b[5~", "PgDn" to "\u001b[6~"),
                    listOf("Ctrl+L" to "\u000c", "Ctrl+Z" to "\u001a", "Ctrl+R" to "\u0012", "Del" to "\u001b[3~"),
                    listOf("F1" to "\u001bOP", "F2" to "\u001bOQ", "F3" to "\u001bOR", "F4" to "\u001bOS")).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        row.forEach { (label, value) -> FilledTonalButton(onClick = { model.send(session.id, value) }, enabled = connected,
                            modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text(label, maxLines = 1) } }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Ltr {
                OutlinedTextField(input, { input = it }, modifier = Modifier.weight(1f), enabled = connected, singleLine = true,
                    placeholder = { Text(tr(if (secretInput) R.string.password else R.string.command)) },
                    visualTransformation = if (secretInput) PasswordVisualTransformation() else VisualTransformation.None,
                    trailingIcon = { IconButton(onClick = { secretInput = !secretInput }) {
                        Icon(if (secretInput) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, tr(R.string.secret_input))
                    } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send, keyboardType = if (secretInput) KeyboardType.Password else KeyboardType.Text),
                    keyboardActions = KeyboardActions(onSend = { send() }), textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
            }
            FilledIconButton(onClick = { send() }, enabled = connected) { Icon(Icons.Outlined.Send, tr(R.string.send)) }
        }
    }
    if (showHistory) AlertDialog(onDismissRequest = { showHistory = false }, title = { Text(tr(R.string.recent)) },
        text = { Column(Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
            if (history.isEmpty()) Text(tr(R.string.no_items))
            history.forEach { command -> TextButton(onClick = { input = command; showHistory = false }) { Text(command, maxLines = 2) } }
        } }, confirmButton = { TextButton(onClick = { showHistory = false }) { Text(tr(R.string.close)) } },
        dismissButton = { TextButton(onClick = { history.clear(); showHistory = false }) { Text(tr(R.string.clear)) } })
    if (showSnippets) AlertDialog(onDismissRequest = { showSnippets = false }, title = { Text(tr(R.string.snippets)) },
        text = { Column(Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
            Text(tr(R.string.snippet_detail), style = MaterialTheme.typography.bodySmall)
            snippets.forEach { s -> TextButton(onClick = { input = s.command.replace('\n', ' '); showSnippets = false }) { Text(s.name) } }
        } }, confirmButton = { TextButton(onClick = { showSnippets = false }) { Text(tr(R.string.close)) } })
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

@Composable private fun MetricsPanel(id: String, model: VesperViewModel) {
    var data by remember(id) { mutableStateOf<ServerMetrics?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun refresh() { if (!loading) { loading = true; scope.launch {
        try { data = model.ssh.metrics(id) } catch (_: Exception) { model.report(R.string.operation_failed) } finally { loading = false }
    } } }
    LaunchedEffect(id) { refresh() }
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(4.dp, 8.dp)) {
        item { SectionHeading(tr(R.string.metrics)) { IconButton(onClick = { refresh() }, enabled = !loading) { Icon(Icons.Outlined.Refresh, tr(R.string.refresh)) } } }
        item { Text(tr(R.string.metrics_detail), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        data?.let { m ->
            items(listOf(R.string.uptime to m.uptime, R.string.memory to m.memory, R.string.disk to m.disk, R.string.load to m.load, R.string.os to m.os)) { (label, value) ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Ltr { Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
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
