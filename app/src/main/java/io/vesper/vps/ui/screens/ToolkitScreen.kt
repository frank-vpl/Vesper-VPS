package io.vesper.vps.ui.screens

import androidx.compose.foundation.layout.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import io.vesper.vps.ssh.KeyGenerator
import kotlinx.coroutines.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.vesper.vps.R
import io.vesper.vps.domain.*
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*
import java.text.DateFormat
import java.util.Date

@Composable fun ToolkitScreen(vault: Vault, model: VesperViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var credential by remember { mutableStateOf<Credential?>(null) }
    var snippet by remember { mutableStateOf<Snippet?>(null) }
    var group by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf<(() -> Unit)?>(null) }
    var isForget by remember { mutableStateOf(false) }
    var query by remember(tab) { mutableStateOf("") }
    val sections = listOf(R.string.credentials, R.string.snippets, R.string.groups, R.string.known_hosts, R.string.activity)
    val counts = remember(vault.hosts) { vault.hosts.groupingBy { it.group }.eachCount() }
    val groups = remember(counts, vault.groups) { (vault.groups + counts.keys).filter(String::isNotBlank).distinct().sorted() }
    val term = query.trim()
    val credentials = remember(vault.credentials, term) {
        if (term.isEmpty()) vault.credentials else vault.credentials.filter { it.name.contains(term, true) }
    }
    val snippets = remember(vault.snippets, term) {
        if (term.isEmpty()) vault.snippets else vault.snippets.filter { it.name.contains(term, true) || it.command.contains(term, true) }
    }
    val list = rememberLazyListState()
    LaunchedEffect(tab, query) { list.scrollToItem(0) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(16.dp)) { LargeHeading(tr(R.string.toolkit), tr(R.string.local_only)) }
        ScrollableTabRow(tab, edgePadding = 12.dp, containerColor = MaterialTheme.colorScheme.background, divider = {}) {
            sections.forEachIndexed { index, label -> Tab(tab == index, onClick = { tab = index }, text = { Text(tr(label), maxLines = 1) }) }
        }
        if ((tab == 0 && vault.credentials.isNotEmpty()) || (tab == 1 && vault.snippets.isNotEmpty())) {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) }, placeholder = { Text(tr(sections[tab])) },
                trailingIcon = { if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Outlined.Close, tr(R.string.clear)) } })
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp)) {
            when (tab) {
                0 -> {
                    item { InfoCard(Icons.Outlined.Shield, tr(R.string.security), tr(R.string.credential_detail)) }
                    item { Button(onClick = { credential = Credential() }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text(tr(R.string.new_credential)) } }
                    items(credentials, key = { it.id }) { c ->
                        Card(onClick = { credential = c }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            ListLine(Icons.Outlined.Key, c.name, tr(if (c.type == Auth.PRIVATE_KEY) R.string.private_key else R.string.password)) {
                                IconButton(onClick = { confirmation = { model.deleteCredential(c.id) }; isForget = false }) { Icon(Icons.Outlined.DeleteOutline, tr(R.string.delete)) }
                            }
                        }
                    }
                    if (credentials.isEmpty()) item { EmptyState(Icons.Outlined.Key, tr(if (query.isBlank()) R.string.no_items else R.string.no_results)) }
                }
                1 -> {
                    item { Text(tr(R.string.snippet_detail), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    item { Button(onClick = { snippet = Snippet() }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text(tr(R.string.new_snippet)) } }
                    if (snippets.isEmpty()) item { EmptyState(Icons.Outlined.Code, tr(if (query.isBlank()) R.string.no_items else R.string.no_results)) }
                    items(snippets, key = { it.id }) { s ->
                        Card(onClick = { snippet = s }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            ListLine(Icons.Outlined.Code, s.name, s.command) {
                                IconButton(onClick = { confirmation = { model.deleteSnippet(s.id) }; isForget = false }) { Icon(Icons.Outlined.DeleteOutline, tr(R.string.delete)) }
                            }
                        }
                    }
                }
                2 -> {
                    item { Button(onClick = { group = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text(tr(R.string.new_group)) } }
                    items(groups, key = { it }) { name ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            ListLine(Icons.Outlined.Folder, name, (counts[name] ?: 0).toString() + " • " + tr(R.string.all_hosts)) {
                                IconButton(onClick = { confirmation = { model.removeGroup(name) }; isForget = false }) { Icon(Icons.Outlined.DeleteOutline, tr(R.string.delete)) }
                            }
                        }
                    }
                    if (groups.isEmpty()) item { EmptyState(Icons.Outlined.Folder, tr(R.string.no_items)) }
                }
                3 -> {
                    items(vault.pins, key = { it.endpoint }) { pin ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            ListLine(Icons.Outlined.VerifiedUser, if (vault.preferences.hideIp) AddressMask.endpoint(pin.endpoint) else pin.endpoint, pin.fingerprint) {
                                TextButton(onClick = { confirmation = { model.forget(pin.endpoint) }; isForget = true }) { Text(tr(R.string.forget)) }
                            }
                        }
                    }
                    if (vault.pins.isEmpty()) item { EmptyState(Icons.Outlined.Shield, tr(R.string.no_items)) }
                }
                else -> {
                    if (vault.events.isNotEmpty()) item {
                        SectionHeading(tr(R.string.activity)) { TextButton(onClick = { confirmation = { model.clearHistory() }; isForget = false }) { Text(tr(R.string.clear)) } }
                    }
                    val dates = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                    items(vault.events.asReversed()) { event ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            ListLine(Icons.Outlined.History, event.host, dates.format(Date(event.time))) {
                                Text(tr(if (event.kind == "CONNECTED") R.string.connected_event else R.string.disconnected_event), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (vault.events.isEmpty()) item { EmptyState(Icons.Outlined.History, tr(R.string.no_items)) }
                }
            }
        }
    }
    credential?.let { CredentialEditor(it, model, { credential = null }) { c -> model.saveCredential(c); credential = null } }
    snippet?.let { SnippetEditor(it, { snippet = null }) { s -> model.saveSnippet(s); snippet = null } }
    if (group) {
        var name by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { group = false }, title = { Text(tr(R.string.new_group)) },
            text = { OutlinedTextField(name, { name = it }, label = { Text(tr(R.string.name)) }, singleLine = true) },
            confirmButton = { Button(onClick = { model.group(name); group = false }, enabled = name.isNotBlank()) { Text(tr(R.string.save)) } },
            dismissButton = { TextButton(onClick = { group = false }) { Text(tr(R.string.cancel)) } })
    }
    confirmation?.let { action ->
        ConfirmDialog(tr(if (isForget) R.string.forget else R.string.delete),
            tr(if (isForget) R.string.forget_warning else R.string.delete_warning), { confirmation = null }, action,
            tr(if (isForget) R.string.forget else R.string.delete))
    }
}
@Composable private fun CredentialEditor(initial: Credential, model: VesperViewModel, close: () -> Unit, save: (Credential) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var type by remember { mutableStateOf(initial.type) }
    var secret by remember { mutableStateOf(initial.secret) }
    var passphrase by remember { mutableStateOf(initial.passphrase) }
    var publicKey by remember { mutableStateOf(initial.publicKey) }
    var busy by remember { mutableStateOf(false) }
    val resolver = LocalContext.current.contentResolver
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val keyFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            try {
                secret = withContext(Dispatchers.IO) {
                    resolver.openInputStream(uri)?.use { stream ->
                        val out = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(4096)
                        var n: Int
                        while (stream.read(buffer).also { n = it } != -1) {
                            require(out.size() + n <= 256 * 1024)
                            out.write(buffer, 0, n)
                        }
                        out.toString("UTF-8")
                    } ?: error("No stream")
                }
                publicKey = ""
            } catch (_: Exception) { model.report(R.string.operation_failed) } finally { busy = false }
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text(tr(if (initial.name.isBlank()) R.string.new_credential else R.string.edit)) },
        text = { Column(Modifier.heightIn(max = 450.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text(tr(R.string.name)) }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                FilterChip(type == Auth.PASSWORD, { if (type != Auth.PASSWORD && !busy) { type = Auth.PASSWORD; secret = ""; passphrase = ""; publicKey = "" } }, { Text(tr(R.string.password)) })
                FilterChip(type == Auth.PRIVATE_KEY, { if (type != Auth.PRIVATE_KEY && !busy) { type = Auth.PRIVATE_KEY; secret = ""; passphrase = ""; publicKey = "" } }, { Text(tr(R.string.private_key)) })
            }
            Ltr {
                OutlinedTextField(secret, { secret = it; publicKey = "" }, label = { Text(tr(if (type == Auth.PASSWORD) R.string.password else R.string.private_key)) },
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = type == Auth.PASSWORD,
                    minLines = if (type == Auth.PASSWORD) 1 else 4)
                if (type == Auth.PRIVATE_KEY && publicKey.isEmpty()) OutlinedTextField(passphrase, { passphrase = it }, label = { Text(tr(R.string.passphrase)) },
                    singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            }
            if (type == Auth.PRIVATE_KEY) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                OutlinedButton(onClick = { keyFile.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(tr(R.string.choose_file)) }
                OutlinedButton(onClick = { busy = true; scope.launch {
                    try {
                        val generated = KeyGenerator.generateRsa()
                        secret = generated.first; publicKey = generated.second; passphrase = ""
                    } catch (_: Exception) { model.report(R.string.operation_failed) } finally { busy = false }
                } }, enabled = !busy && secret.isEmpty(), modifier = Modifier.fillMaxWidth()) { Text(tr(R.string.generate_key)) }
                if (publicKey.isNotEmpty()) TextButton(onClick = {
                    clipboard.setText(AnnotatedString(publicKey)); model.report(R.string.public_key_copied)
                }) { Text(tr(R.string.copy_public_key)) }
            }
        } },
        confirmButton = { Button(onClick = { save(initial.copy(name = name.trim(), type = type, secret = secret, passphrase = passphrase, publicKey = publicKey)) },
            enabled = !busy && name.isNotBlank() && secret.isNotEmpty()) { Text(tr(R.string.save)) } },
        dismissButton = { TextButton(close) { Text(tr(R.string.cancel)) } })
}
