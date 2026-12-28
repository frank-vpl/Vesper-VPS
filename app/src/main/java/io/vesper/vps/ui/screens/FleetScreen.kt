package io.vesper.vps.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.vesper.vps.R
import io.vesper.vps.domain.*
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*

@Composable fun FleetScreen(vault: Vault, sessions: List<TerminalSession>, model: VesperViewModel, onConnect: (Host) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var recent by rememberSaveable { mutableStateOf(false) }
    var quick by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<Host?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var remove by remember { mutableStateOf<Host?>(null) }
    val selected = vault.hosts.firstOrNull { it.id == selectedId }
    val connectedIds = sessions.filter { it.state == ConnectionState.CONNECTED }.map { it.host.id }.toSet()
    val groups = (vault.groups + vault.hosts.map { it.group }).filter(String::isNotBlank).distinct().sorted()
    val visible = remember(vault.hosts, query, group, filter, recent, connectedIds) {
        vault.hosts.filter { host ->
            (group.isEmpty() || host.group == group) &&
                (filter != 1 || host.id in connectedIds) && (filter != 2 || host.favorite) &&
                (query.isBlank() || listOf(host.name, host.address, host.group, host.user, host.os.display).any { it.contains(query.trim(), true) })
        }.sortedWith(if (recent) compareByDescending<Host> { it.lastUsed }.thenBy { it.name.lowercase() }
            else compareByDescending<Host> { it.favorite }.thenBy { it.name.lowercase() })
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 740.dp
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LazyColumn(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp)) {
                item {
                    LargeHeading(tr(R.string.your_servers), tr(R.string.manage_servers)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalIconButton(onClick = { model.preferences { it.copy(hideIp = !it.hideIp) } }) {
                                Icon(if (vault.preferences.hideIp) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, tr(R.string.hide_ip))
                            }
                            FilledIconButton(onClick = { editor = Host() }) { Icon(Icons.Outlined.Add, tr(R.string.new_host)) }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryTile(Modifier.weight(1f), vault.hosts.size, tr(R.string.all_hosts), Icons.Outlined.Dns, filter == 0) { filter = 0 }
                        SummaryTile(Modifier.weight(1f), connectedIds.size, tr(R.string.connected), Icons.Outlined.Bolt, filter == 1) { filter = 1 }
                        SummaryTile(Modifier.weight(1f), vault.hosts.count { it.favorite }, tr(R.string.favorites), Icons.Outlined.StarOutline, filter == 2) { filter = 2 }
                    }
                }
                item {
                    OutlinedButton(onClick = { quick = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Bolt, null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr(R.string.quick_connect))
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                            placeholder = { Text(tr(R.string.search_hosts), maxLines = 1) },
                            leadingIcon = { Icon(Icons.Outlined.Search, null) },
                            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, tr(R.string.clear)) } })
                        FilledTonalIconButton(onClick = { recent = !recent }) {
                            Icon(if (recent) Icons.Outlined.History else Icons.Outlined.SortByAlpha, tr(R.string.sort))
                        }
                    }
                }
                if (groups.isNotEmpty()) item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        item { FilterChip(group.isEmpty(), { group = "" }, { Text(tr(R.string.all)) }) }
                        items(groups, key = { it }) { name -> FilterChip(group == name, { group = name }, { Text("$name • ${vault.hosts.count { it.group == name }}") }) }
                    }
                }
                item { SectionHeading(tr(R.string.all_hosts)) { Text(visible.size.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
                if (visible.isEmpty()) item {
                    EmptyState(Icons.Outlined.Dns, tr(if (vault.hosts.isEmpty()) R.string.no_hosts else R.string.no_results),
                        if (vault.hosts.isEmpty()) tr(R.string.no_hosts_detail) else null) {
                        if (vault.hosts.isEmpty()) Button(onClick = { editor = Host() }) { Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text(tr(R.string.new_host)) }
                    }
                }
                items(visible, key = { it.id }) { host ->
                    val state = sessions.lastOrNull { it.host.id == host.id }?.state
                    HostCard(host, state, selectedId == host.id && wide, vault.credentials.any { it.id == host.credentialId }, vault.preferences.hideIp, { selectedId = host.id }, { onConnect(host) })
                }
            }
            if (wide) {
                VerticalDivider()
                Column(Modifier.widthIn(min = 290.dp, max = 390.dp).weight(.75f).fillMaxHeight().padding(end = 16.dp, top = 16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (selected == null) EmptyState(Icons.Outlined.Dns, tr(R.string.your_servers), tr(R.string.manage_servers))
                    else HostDetails(selected, sessions.lastOrNull { it.host.id == selected.id }?.state, vault.preferences.hideIp,
                        { onConnect(selected) }, { editor = selected }, { remove = selected }, { model.favorite(selected) })
                }
            }
        }
        if (!wide && selected != null) {
            AlertDialog(onDismissRequest = { selectedId = null }, title = { Text(selected.name) },
                text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                    HostDetails(selected, sessions.lastOrNull { it.host.id == selected.id }?.state, vault.preferences.hideIp,
                        { selectedId = null; onConnect(selected) }, { editor = selected; selectedId = null },
                        { remove = selected; selectedId = null }, { model.favorite(selected) })
                } }, confirmButton = { TextButton(onClick = { selectedId = null }) { Text(tr(R.string.close)) } })
        }
    }
    if (quick) {
        var endpoint by remember { mutableStateOf("") }
        val host = remember(endpoint) { QuickConnect.parse(endpoint) }
        AlertDialog(onDismissRequest = { quick = false }, title = { Text(tr(R.string.quick_connect)) },
            text = { Ltr { OutlinedTextField(endpoint, { endpoint = it }, singleLine = true,
                placeholder = { Text("ssh root@example.org -p 22") }) } },
            confirmButton = { Button(onClick = { host?.let(onConnect); quick = false }, enabled = host != null) { Text(tr(R.string.connect)) } },
            dismissButton = { TextButton(onClick = { quick = false }) { Text(tr(R.string.cancel)) } })
    }
    editor?.let { HostEditor(it, vault, { editor = null }, { host, password, clear -> model.saveHost(host, password, clear); editor = null }) }
    remove?.let { host -> ConfirmDialog(tr(R.string.delete), tr(R.string.delete_warning), { remove = null }, { model.deleteHost(host.id); selectedId = null }, tr(R.string.delete)) }
}

@Composable private fun SummaryTile(modifier: Modifier, count: Int, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean, action: () -> Unit) {
    Card(onClick = action, modifier = modifier, colors = CardDefaults.cardColors(containerColor =
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, null, tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
@Composable private fun HostCard(host: Host, state: ConnectionState?, selected: Boolean, hasCredential: Boolean, hideIp: Boolean, detail: () -> Unit, connect: () -> Unit) {
    OutlinedCard(onClick = detail, modifier = Modifier.fillMaxWidth(), colors = CardDefaults.outlinedCardColors(
        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            OsIcon(host.os)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(host.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (host.favorite) Icon(Icons.Outlined.Star, tr(R.string.favorite), tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                }
                Ltr { Text(host.displayAddress(hideIp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state != null) StatusPill(state) else Text(host.os.display, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (host.group.isNotBlank()) Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(host.group, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                    if (hasCredential) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Outlined.Lock, tr(R.string.password_saved), modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(tr(R.string.password_saved), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            FilledTonalIconButton(onClick = connect) { Icon(Icons.Outlined.Terminal, tr(R.string.connect)) }
        }
    }
}
@Composable private fun HostDetails(host: Host, state: ConnectionState?, hideIp: Boolean, connect: () -> Unit, edit: () -> Unit, delete: () -> Unit, favorite: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OsIcon(host.os, 56.dp)
            Column(Modifier.weight(1f)) {
                Text(host.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(host.os.display, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = favorite) { Icon(if (host.favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder, tr(R.string.favorite)) }
        }
        Ltr { Text(host.displayAddress(hideIp), style = MaterialTheme.typography.bodyMedium) }
        state?.let { StatusPill(it) }
        if (host.group.isNotBlank()) Text(host.group, style = MaterialTheme.typography.labelLarge)
        if (host.notes.isNotBlank()) Text(host.notes, style = MaterialTheme.typography.bodyMedium)
        Button(connect, Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Terminal, null); Spacer(Modifier.width(8.dp)); Text(tr(R.string.connect)) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(edit, Modifier.weight(1f)) { Text(tr(R.string.edit)) }
            OutlinedButton(delete, Modifier.weight(1f)) { Text(tr(R.string.delete), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable fun HostEditor(host: Host, vault: Vault, dismiss: () -> Unit, save: (Host, String?, Boolean) -> Unit) {
    var name by remember(host) { mutableStateOf(host.name) }
    var address by remember(host) { mutableStateOf(host.address) }
    var port by remember(host) { mutableStateOf(host.port.toString()) }
    var user by remember(host) { mutableStateOf(host.user) }
    var group by remember(host) { mutableStateOf(host.group) }
    var os by remember(host) { mutableStateOf(host.os) }
    var notes by remember(host) { mutableStateOf(host.notes) }
    var credential by remember(host) { mutableStateOf(host.credentialId) }
    var password by remember(host) { mutableStateOf("") }
    var showPassword by remember(host) { mutableStateOf(false) }
    var clearPassword by remember(host) { mutableStateOf(false) }
    val savedCredential = vault.credentials.firstOrNull { it.id == credential }
    val hasSavedPassword = savedCredential?.type == Auth.PASSWORD
    var showOs by remember { mutableStateOf(false) }
    var showCred by remember { mutableStateOf(false) }
    val revised = host.copy(name = name.trim(), address = address.trim().removePrefix("[").removeSuffix("]"), port = port.toIntOrNull() ?: 0,
        user = user.trim(), group = group.trim(), os = os, notes = notes, credentialId = credential)
    AlertDialog(onDismissRequest = dismiss,
        title = { Text(tr(if (vault.hosts.any { it.id == host.id }) R.string.edit_host else R.string.new_host)) },
        text = {
            Column(Modifier.heightIn(max = 510.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(tr(R.string.name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Ltr {
                    OutlinedTextField(address, { address = it }, label = { Text(tr(R.string.address)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(user, { user = it }, label = { Text(tr(R.string.username)) }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text(tr(R.string.port)) }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.width(90.dp))
                    }
                }
                Text(tr(R.string.os), style = MaterialTheme.typography.labelMedium)
                Box {
                    OutlinedButton(onClick = { showOs = true }, modifier = Modifier.fillMaxWidth()) {
                        OsIcon(os, 30.dp); Spacer(Modifier.width(8.dp)); Text(os.display, Modifier.weight(1f)); Icon(Icons.Outlined.ExpandMore, null)
                    }
                    DropdownMenu(showOs, { showOs = false }, Modifier.heightIn(max = 320.dp)) {
                        Os.entries.forEach { option -> DropdownMenuItem(text = { Text(option.display) }, leadingIcon = { OsIcon(option, 30.dp) },
                            onClick = { os = option; showOs = false }) }
                    }
                }
                OutlinedTextField(group, { group = it }, label = { Text(tr(R.string.group)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { showCred = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Key, null); Spacer(Modifier.width(8.dp)); Text(vault.credentials.firstOrNull { it.id == credential }?.name ?: tr(R.string.none), Modifier.weight(1f))
                    }
                    DropdownMenu(showCred, { showCred = false }) {
                        DropdownMenuItem(text = { Text(tr(R.string.none)) }, onClick = { credential = null; showCred = false })
                        vault.credentials.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { credential = c.id; showCred = false }) }
                    }
                }
                Ltr {
                    OutlinedTextField(password, { password = it; if (it.isNotEmpty()) clearPassword = false },
                        label = { Text(tr(R.string.saved_password)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        placeholder = { if (hasSavedPassword && !clearPassword) Text("••••••••") },
                        visualTransformation = if (showPassword) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = { IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                tr(if (showPassword) R.string.hide_password else R.string.show_password))
                        } })
                }
                Text(tr(R.string.saved_password_detail), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (hasSavedPassword) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(clearPassword, { clearPassword = it; if (it) password = "" })
                    Text(tr(R.string.clear_saved_password), style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(notes, { notes = it }, label = { Text(tr(R.string.notes)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        }, confirmButton = { Button({ save(revised, password.ifEmpty { null }, clearPassword) }, enabled = revised.valid()) { Text(tr(R.string.save)) } },
        dismissButton = { TextButton(dismiss) { Text(tr(R.string.cancel)) } })
}

@Composable fun ConnectDialog(host: Host, credentials: List<Credential>, dismiss: () -> Unit, connect: (Credential) -> Unit) {
    var selected by remember { mutableStateOf(host.credentialId?.takeIf { id -> credentials.any { it.id == id } }) }
    var mode by remember { mutableStateOf(Auth.PASSWORD) }
    var secret by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val saved = credentials.firstOrNull { it.id == selected }
    AlertDialog(onDismissRequest = dismiss, title = { Text(host.name) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Ltr { Text(host.displayAddress(hideIp)) }
            Text(tr(R.string.no_credential), style = MaterialTheme.typography.bodySmall)
            if (credentials.isNotEmpty()) Box {
                OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) { Text(saved?.name ?: tr(R.string.choose_credential)); Icon(Icons.Outlined.ExpandMore, null) }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem(text = { Text(tr(R.string.none)) }, onClick = { selected = null; menu = false })
                    credentials.forEach { c -> DropdownMenuItem(text = { Text(c.name) }, onClick = { selected = c.id; menu = false }) }
                }
            }
            if (saved == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(mode == Auth.PASSWORD, { mode = Auth.PASSWORD }, { Text(tr(R.string.password)) })
                    FilterChip(mode == Auth.PRIVATE_KEY, { mode = Auth.PRIVATE_KEY }, { Text(tr(R.string.private_key)) })
                }
                OutlinedTextField(secret, { secret = it }, label = { Text(tr(if (mode == Auth.PASSWORD) R.string.password else R.string.private_key)) },
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = mode == Auth.PASSWORD,
                    minLines = if (mode == Auth.PASSWORD) 1 else 3)
                if (mode == Auth.PRIVATE_KEY) OutlinedTextField(passphrase, { passphrase = it }, label = { Text(tr(R.string.passphrase)) },
                    visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }
    }, confirmButton = { Button(onClick = { connect(saved ?: Credential(name = host.name, type = mode, secret = secret, passphrase = passphrase)); dismiss() },
        enabled = saved != null || secret.isNotEmpty()) { Text(tr(R.string.connect)) } }, dismissButton = { TextButton(dismiss) { Text(tr(R.string.cancel)) } })
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 390, heightDp = 720, showBackground = true)
@Composable private fun FleetDesignPreview() {
    VesperTheme(Appearance.DARK) {
        Surface {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LargeHeading("Your servers", "Manage your infrastructure")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryTile(Modifier.weight(1f), 3, "All hosts", Icons.Outlined.Dns, true) {}
                    SummaryTile(Modifier.weight(1f), 1, "Connected", Icons.Outlined.Bolt, false) {}
                    SummaryTile(Modifier.weight(1f), 2, "Favorites", Icons.Outlined.StarOutline, false) {}
                }
                HostCard(Host(name = "Northstar", address = "northstar.example.invalid", os = Os.UBUNTU, group = "Production", favorite = true),
                    ConnectionState.CONNECTED, false, true, true, {}, {})
                HostCard(Host(name = "Harbor", address = "harbor.example.invalid", os = Os.DEBIAN, group = "Staging"),
                    null, false, false, true, {}, {})
                HostCard(Host(name = "Orbit", address = "orbit.example.invalid", os = Os.ARCH),
                    ConnectionState.RECONNECTING, false, false, true, {}, {})
            }
        }
    }
}
