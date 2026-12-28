package io.vesper.vps.ui

import android.app.Activity
import android.content.Intent
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.vesper.vps.R
import io.vesper.vps.domain.*
import io.vesper.vps.ssh.SessionService
import io.vesper.vps.ui.components.*
import io.vesper.vps.ui.screens.*

private enum class Destination(val title: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    FLEET(R.string.fleet, Icons.Outlined.Dns), SESSIONS(R.string.sessions, Icons.Outlined.Terminal),
    TOOLKIT(R.string.toolkit, Icons.Outlined.Widgets), SETTINGS(R.string.settings, Icons.Outlined.Settings)
}

@Composable fun VesperRoot(model: VesperViewModel) {
    val vault by model.vault.collectAsStateWithLifecycle()
    val ready by model.ready.collectAsStateWithLifecycle()
    val unavailable by model.unavailable.collectAsStateWithLifecycle()
    val sessions by model.sessions.collectAsStateWithLifecycle()
    val working by model.working.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var route by rememberSaveable { mutableStateOf(Destination.FLEET) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var fleetGroup by rememberSaveable { mutableStateOf("") }
    var connecting by remember { mutableStateOf<Host?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val active = sessions.any { it.state !in setOf(ConnectionState.ERROR, ConnectionState.CLOSED) }
    LaunchedEffect(model, context) {
        model.notice.collect { message -> snackbar.showSnackbar(context.getString(message)) }
    }
    val inSession = route == Destination.SESSIONS && sessions.isNotEmpty() && ready && !unavailable
    val lightBars = if (inSession) vault.preferences.palette.isLight else vault.preferences.appearance == Appearance.LIGHT ||
        (vault.preferences.appearance == Appearance.SYSTEM && !isSystemInDarkTheme())
    LaunchedEffect(vault.preferences.secureScreen, lightBars, ready) {
        val window = generateSequence(context) { value -> (value as? ContextWrapper)?.baseContext?.takeIf { it !== value } }
            .filterIsInstance<Activity>().firstOrNull()?.window ?: return@LaunchedEffect
        if (!ready || vault.preferences.secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }
    LaunchedEffect(active, vault.preferences.keepAlive) {
        val intent = Intent(context, SessionService::class.java)
        if (active && vault.preferences.keepAlive) {
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { model.report(R.string.operation_failed) }
        } else context.stopService(intent)
    }
    LaunchedEffect(route, sessions, selectedId) {
        if (route == Destination.SESSIONS && selectedId != null && model.sessions.value.none { it.id == selectedId }) {
            selectedId = model.sessions.value.lastOrNull()?.id
            if (selectedId == null) route = Destination.FLEET
        }
    }
    BackHandler(route != Destination.FLEET) { route = Destination.FLEET }
    VesperTheme(vault.preferences.appearance) {
        if (!ready || unavailable) {
            Surface(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp), contentAlignment = Alignment.Center) {
                    if (!ready) Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(); Text(tr(R.string.loading))
                    } else EmptyState(Icons.Outlined.Shield, tr(R.string.vault_unavailable))
                }
            }
        } else BoxWithConstraints(Modifier.fillMaxSize()) {
            val wide = maxWidth >= 700.dp
            val navigationState = rememberSaveableStateHolder()
            Scaffold(
                containerColor = if (inSession) Color(vault.preferences.palette.background) else MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
                modifier = Modifier.fillMaxSize(),
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    if (!wide && !inSession) NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 0.dp) {
                        Destination.entries.forEach { dest ->
                            NavigationBarItem(selected = route == dest, onClick = { route = dest }, icon = {
                                if (dest == Destination.SESSIONS && sessions.isNotEmpty()) BadgedBox(badge = { Badge { Text(sessions.size.toString()) } }) { Icon(dest.icon, null) }
                                else Icon(dest.icon, null)
                            }, label = { Text(tr(dest.title), maxLines = 1) })
                        }
                    }
                }
            ) { padding ->
                Row(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                    if (wide && !inSession) {
                        NavigationRail {
                            Spacer(Modifier.height(12.dp))
                            Destination.entries.forEach { dest ->
                                NavigationRailItem(selected = route == dest, onClick = { route = dest },
                                    icon = { Icon(dest.icon, null) }, label = { Text(tr(dest.title), maxLines = 1) })
                            }
                        }
                        VerticalDivider()
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        navigationState.SaveableStateProvider(route.name) {
                            when (route) {
                                Destination.FLEET -> FleetScreen(vault, sessions, model, fleetGroup, { fleetGroup = it }, resume = { id ->
                                    selectedId = id
                                    route = Destination.SESSIONS
                                }) { host ->
                                    val existing = sessions.lastOrNull { it.host.id == host.id && it.state !in setOf(ConnectionState.ERROR, ConnectionState.CLOSED) }
                                    val saved = vault.credentials.firstOrNull { it.id == host.credentialId }
                                    if (existing != null) { selectedId = existing.id; route = Destination.SESSIONS }
                                    else if (saved != null) model.connect(host, saved)?.let { selectedId = it; route = Destination.SESSIONS }
                                    else connecting = host
                                }
                                Destination.SESSIONS -> SessionsScreen(sessions, selectedId, vault, model, { selectedId = it },
                                    { route = Destination.FLEET }, { host ->
                                        val saved = vault.credentials.firstOrNull { it.id == host.credentialId }
                                        if (saved != null) model.connect(host, saved)?.let { selectedId = it } else connecting = host
                                    })
                                Destination.TOOLKIT -> ToolkitScreen(vault, model) { name -> fleetGroup = name; route = Destination.FLEET }
                                Destination.SETTINGS -> SettingsScreen(vault.preferences, model, working)
                            }
                        }
                    }
                }
            }
        }
        connecting?.let { host -> ConnectDialog(host, vault.credentials, vault.preferences.hideIp, { connecting = null }) { c ->
            model.connect(host, c)?.let { selectedId = it; route = Destination.SESSIONS }
        } }
        sessions.firstOrNull { it.state == ConnectionState.TRUST_REQUIRED && it.trust != null }?.let { TrustDialog(it, model) }
    }
}
