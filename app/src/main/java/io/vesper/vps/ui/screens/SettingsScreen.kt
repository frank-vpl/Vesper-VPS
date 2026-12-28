package io.vesper.vps.ui.screens

import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import io.vesper.vps.BuildConfig
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.vesper.vps.R
import io.vesper.vps.domain.*
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*

@Composable fun SettingsScreen(p: Preferences, model: VesperViewModel, working: Boolean) {
    val context = LocalContext.current
    var notificationGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationGranted = it }
    var showThemes by remember { mutableStateOf(false) }
    var languageMenu by remember { mutableStateOf(false) }
    var backupMode by remember { mutableStateOf<Boolean?>(null) }
    var pendingPassword by remember { mutableStateOf("") }
    val exportZip = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null && pendingPassword.isNotEmpty()) model.backup(uri, pendingPassword)
        pendingPassword = ""
    }
    val importZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && pendingPassword.isNotEmpty()) model.restore(uri, pendingPassword)
        pendingPassword = ""
    }
    val languages = linkedMapOf("en" to "English", "ar" to "العربية", "fa" to "فارسی", "zh" to "简体中文",
        "ru" to "Русский", "tr" to "Türkçe", "de" to "Deutsch", "fr" to "Français")
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 28.dp)) {
        item { LargeHeading(tr(R.string.settings), tr(R.string.local_only)) }
        item { SectionHeading(tr(R.string.appearance)) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf(Appearance.DARK to R.string.dark, Appearance.LIGHT to R.string.light, Appearance.SYSTEM to R.string.system).forEach { (appearance, id) ->
                            item { FilterChip(p.appearance == appearance, { model.preferences { it.copy(appearance = appearance) } }, { Text(tr(id), maxLines = 1) }) }
                        }
                    }
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(R.string.language), Modifier.weight(1f))
                        Box {
                            OutlinedButton(onClick = { languageMenu = true }) { Text(languages[p.language] ?: "English"); Icon(Icons.Outlined.ExpandMore, null) }
                            DropdownMenu(languageMenu, { languageMenu = false }) {
                                languages.forEach { (code, name) ->
                                    DropdownMenuItem(text = { Text(name) }, onClick = {
                                        languageMenu = false
                                        context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putString("locale", code).apply()
                                        model.preferences { it.copy(language = code) }
                                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
        item { SectionHeading(tr(R.string.terminal)) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var font by remember(p.fontSize) { mutableFloatStateOf(p.fontSize.toFloat()) }
                    val theme = p.palette
                    Surface(onClick = { showThemes = true }, color = Color(theme.background), shape = MaterialTheme.shapes.medium) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Palette, tr(R.string.terminal_theme), tint = Color(theme.accent), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(theme.display, color = Color(theme.foreground), style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.Outlined.ExpandMore, null, tint = Color(theme.accent))
                            }
                            Ltr {
                                Text("root@vesper:~# uptime\n 09:41   up 16 days\n~ $ ▌", color = Color(theme.foreground), fontFamily = FontFamily.Monospace,
                                    fontSize = font.sp, lineHeight = (font * 1.32f).sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(R.string.font_size), Modifier.weight(1f)); Text(font.toInt().toString() + " sp", color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(font, { font = it }, valueRange = 10f..22f, steps = 11,
                        onValueChangeFinished = { model.preferences { it.copy(fontSize = font.toInt()) } })
                }
            }
        }
        item {
            SettingSwitch(tr(R.string.autocomplete), tr(R.string.autocomplete_detail), p.autocomplete) { enabled ->
                model.preferences { it.copy(autocomplete = enabled) }
            }
        }
        item { SectionHeading(tr(R.string.network)) }
        item { SettingSwitch(tr(R.string.auto_reconnect), tr(R.string.reconnect_detail), p.reconnect) { value -> model.preferences { it.copy(reconnect = value) } } }
        item { SettingSwitch(tr(R.string.keep_alive), tr(R.string.keep_alive_detail), p.keepAlive) { value -> model.preferences { it.copy(keepAlive = value) } } }
        if (!notificationGranted && Build.VERSION.SDK_INT >= 33) item {
            OutlinedButton(onClick = { requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth()) {
                Text(tr(R.string.notification_permission))
            }
        }
        item { SettingSwitch(tr(R.string.low_power), tr(R.string.low_power_detail), p.lowPower) { value -> model.preferences { it.copy(lowPower = value) } } }
        item { SectionHeading(tr(R.string.security)) }
        item { SettingSwitch(tr(R.string.secure_screen), tr(R.string.secure_screen_detail), p.secureScreen) { value -> model.preferences { it.copy(secureScreen = value) } } }
        item { SettingSwitch(tr(R.string.hide_ip), tr(R.string.hide_ip_detail), p.hideIp) { value -> model.preferences { it.copy(hideIp = value) } } }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(tr(R.string.backup_detail), style = MaterialTheme.typography.bodyMedium)
                    if (working) LinearProgressIndicator(Modifier.fillMaxWidth())
                    Button(onClick = { backupMode = true }, enabled = !working, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.FileUpload, null); Spacer(Modifier.width(7.dp)); Text(tr(R.string.backup))
                    }
                    OutlinedButton(onClick = { backupMode = false }, enabled = !working, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.FileDownload, null); Spacer(Modifier.width(7.dp)); Text(tr(R.string.restore))
                    }
                }
            }
        }
        item { SectionHeading(tr(R.string.battery)) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr(R.string.battery_detail), style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }) {
                        Text(tr(R.string.battery_settings))
                    }
                }
            }
        }
        item { SectionHeading(tr(R.string.about)) }
        item { AboutCard { model.report(R.string.link_unavailable) } }
    }
    if (showThemes) TerminalThemeDialog(p.palette, { showThemes = false }) { theme ->
        model.preferences { it.copy(palette = theme) }
    }
    backupMode?.let { export ->
        var password by remember(export) { mutableStateOf("") }
        var repeat by remember(export) { mutableStateOf("") }
        AlertDialog(onDismissRequest = { backupMode = null }, title = { Text(tr(if (export) R.string.backup else R.string.restore)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(if (export) R.string.backup_detail else R.string.restore_detail))
                OutlinedTextField(password, { password = it }, label = { Text(tr(if (export) R.string.backup_password else R.string.passphrase)) },
                    visualTransformation = PasswordVisualTransformation(), singleLine = true)
                if (export) OutlinedTextField(repeat, { repeat = it }, label = { Text(tr(R.string.repeat_password)) },
                    visualTransformation = PasswordVisualTransformation(), singleLine = true)
            } },
            confirmButton = { Button(onClick = {
                pendingPassword = password
                backupMode = null
                if (export) exportZip.launch("vesper-vault.zip") else importZip.launch(arrayOf("application/zip", "application/octet-stream"))
            }, enabled = if (export) password.length >= 12 && password == repeat else password.isNotEmpty()) { Text(tr(R.string.choose_file)) } },
            dismissButton = { TextButton(onClick = { backupMode = null }) { Text(tr(R.string.cancel)) } })
    }
}
@Composable private fun SettingSwitch(title: String, description: String, value: Boolean, change: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Row(Modifier.fillMaxWidth().toggleable(value = value, role = Role.Switch, onValueChange = change).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Switch(value, onCheckedChange = null)
        }
    }
}

@Composable private fun AboutCard(unavailable: () -> Unit) {
    val context = LocalContext.current
    val c = MaterialTheme.colorScheme
    val email = "h3dev.pira@gmail.com"
    val github = "https://github.com/frank-vpl/Vesper-VPS"
    fun launchLink(destination: String) {
        val action = if (destination.startsWith("mailto:")) Intent.ACTION_SENDTO else Intent.ACTION_VIEW
        try {
            context.startActivity(Intent(action, Uri.parse(destination)))
        } catch (_: android.content.ActivityNotFoundException) {
            unavailable()
        } catch (_: SecurityException) {
            unavailable()
        }
    }
    @Composable fun Contact(icon: ImageVector, label: String, value: String, destination: String) {
        Row(Modifier.fillMaxWidth().clickable { launchLink(destination) }.padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = c.primary, modifier = Modifier.size(21.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                Ltr { SelectionContainer { Text(value, style = MaterialTheme.typography.bodyMedium, color = c.onSurface) } }
            }
            Icon(Icons.Outlined.OpenInNew, null, tint = c.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }
    Surface(color = c.surfaceContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(c.primaryContainer), contentAlignment = Alignment.Center) {
                    Text("HP", color = c.onPrimaryContainer, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Text(tr(R.string.developer), style = MaterialTheme.typography.labelMedium, color = c.primary)
                    Text("Hossein Pira", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = c.outlineVariant)
            Contact(Icons.Outlined.Send, "Telegram", "@h3dev", "https://t.me/h3dev")
            Contact(Icons.Outlined.Email, tr(R.string.email), email, "mailto:$email")
            Contact(Icons.Outlined.Code, "GitHub", github, github)
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = c.outlineVariant)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Vesper VPS " + BuildConfig.VERSION_NAME + " • Android 6+", style = MaterialTheme.typography.titleSmall)
                Text(tr(R.string.terminal_detail), color = c.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
