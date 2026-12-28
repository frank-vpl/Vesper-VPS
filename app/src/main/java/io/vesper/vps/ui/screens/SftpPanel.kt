package io.vesper.vps.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.vesper.vps.R
import io.vesper.vps.domain.RemoteFile
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*
import kotlinx.coroutines.*

@Composable fun SftpPanel(id: String, model: VesperViewModel) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var path by remember(id) { mutableStateOf(".") }
    var entries by remember(id) { mutableStateOf(emptyList<RemoteFile>()) }
    var busy by remember { mutableStateOf(false) }
    var download by remember { mutableStateOf<RemoteFile?>(null) }
    var folder by remember { mutableStateOf(false) }

    fun load(target: String) {
        if (busy) return
        busy = true
        scope.launch {
            try { val result = model.ssh.list(id, target); path = result.first; entries = result.second }
            catch (_: Exception) { model.report(R.string.operation_failed) }
            finally { busy = false }
        }
    }
    LaunchedEffect(id) { load(".") }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val file = download
        download = null
        if (uri != null && file != null) {
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val stream = resolver.openOutputStream(uri, "wt") ?: error("No stream")
                        stream.use { model.ssh.download(id, file.path, it) }
                    }
                    model.report(R.string.transfer_done)
                } catch (_: Exception) { model.report(R.string.transfer_failed) } finally { busy = false }
            }
        }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val destination = path
            busy = true
            scope.launch {
                var transferred = false
                try {
                    withContext(Dispatchers.IO) {
                        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                            if (it.moveToFirst()) it.getString(0) else null
                        } ?: error("No filename")
                        require(validFilename(name))
                        val stream = resolver.openInputStream(uri) ?: error("No stream")
                        stream.use { model.ssh.upload(id, destination.trimEnd('/') + "/" + name, it) }
                    }
                    transferred = true
                    model.report(R.string.transfer_done)
                } catch (_: Exception) { model.report(R.string.transfer_failed) } finally { busy = false }
                if (transferred) load(destination)
            }
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Ltr { Text(path, style = MaterialTheme.typography.bodyMedium) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(onClick = { load(path.trimEnd('/').substringBeforeLast('/', "").ifBlank { "/" }) }, enabled = !busy) { Icon(Icons.Outlined.DriveFolderUpload, tr(R.string.parent_directory)) }
            FilledTonalIconButton(onClick = { load(path) }, enabled = !busy) { Icon(Icons.Outlined.Refresh, tr(R.string.refresh)) }
            FilledTonalIconButton(onClick = { folder = true }, enabled = !busy) { Icon(Icons.Outlined.CreateNewFolder, tr(R.string.new_folder)) }
            Button(onClick = { openFile.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.weight(1f)) { Icon(Icons.Outlined.Upload, null); Spacer(Modifier.width(5.dp)); Text(tr(R.string.upload)) }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(entries, key = { it.path }) { entry ->
                Card(onClick = { if (!busy) { if (entry.directory) load(entry.path) else { download = entry; saveFile.launch(entry.name) } } },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    ListLine(if (entry.directory) Icons.Outlined.Folder else Icons.Outlined.InsertDriveFile, entry.name,
                        if (entry.directory) null else formatBytes(entry.size)) {
                        Icon(if (entry.directory) Icons.Outlined.ChevronRight else Icons.Outlined.Download, null)
                    }
                }
            }
            if (entries.isEmpty() && !busy) item { EmptyState(Icons.Outlined.Folder, tr(R.string.no_items)) }
        }
    }
    if (folder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { folder = false }, title = { Text(tr(R.string.new_folder)) },
            text = { OutlinedTextField(name, { name = it }, label = { Text(tr(R.string.folder_name)) }, singleLine = true) },
            confirmButton = { Button(onClick = {
                folder = false; busy = true; scope.launch {
                    try { model.ssh.mkdir(id, path.trimEnd('/') + "/" + name); model.report(R.string.success) }
                    catch (_: Exception) { model.report(R.string.operation_failed) } finally { busy = false }; load(path)
                }
            }, enabled = validFilename(name)) { Text(tr(R.string.save)) } },
            dismissButton = { TextButton(onClick = { folder = false }) { Text(tr(R.string.cancel)) } })
    }
}
private fun validFilename(name: String) = name.isNotBlank() && name !in setOf(".", "..") && name.none { it == '/' || it == '\\' || it.isISOControl() }
private fun formatBytes(size: Long): String = when {
    size >= 1024L * 1024 * 1024 -> String.format(java.util.Locale.ROOT, "%.1f GiB", size / 1073741824.0)
    size >= 1024L * 1024 -> String.format(java.util.Locale.ROOT, "%.1f MiB", size / 1048576.0)
    size >= 1024 -> String.format(java.util.Locale.ROOT, "%.1f KiB", size / 1024.0)
    else -> "$size B"
}
