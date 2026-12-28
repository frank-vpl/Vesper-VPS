package io.vesper.vps.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.vesper.vps.R
import io.vesper.vps.domain.RemoteFile
import io.vesper.vps.domain.RemoteRename
import io.vesper.vps.domain.TransferFormat
import io.vesper.vps.domain.TransferProgress
import io.vesper.vps.ssh.SshManager
import io.vesper.vps.ui.VesperViewModel
import io.vesper.vps.ui.components.*
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalFoundationApi::class)
@Composable fun SftpPanel(id: String, model: VesperViewModel) {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    var path by remember(id) { mutableStateOf(".") }
    var entries by remember(id) { mutableStateOf(emptyList<RemoteFile>()) }
    var search by remember(id) { mutableStateOf(false) }
    var query by remember(id) { mutableStateOf("") }
    val matches = remember(entries, query) {
        if (query.isBlank()) entries else entries.filter { it.name.contains(query.trim(), true) }
    }
    val listState = rememberLazyListState()
    val crumbs = remember(path) {
        val parts = path.split('/').filter { it.isNotBlank() && it != "." }
        listOf("/" to "/") + parts.mapIndexed { index, part -> part to parts.take(index + 1).joinToString("/", prefix = "/") }
    }
    val trailState = rememberLazyListState()
    LaunchedEffect(path) { trailState.scrollToItem(crumbs.lastIndex) }
    LaunchedEffect(query, path) { listState.scrollToItem(0) }
    var loading by remember { mutableStateOf(false) }
    var download by remember { mutableStateOf<RemoteFile?>(null) }
    var folder by remember { mutableStateOf(false) }
    var actions by remember { mutableStateOf<RemoteFile?>(null) }
    var destinationFor by remember { mutableStateOf<Pair<RemoteFile, Boolean>?>(null) } // entry to copy?
    var deleteFor by remember { mutableStateOf<RemoteFile?>(null) }
    var renameFor by remember { mutableStateOf<RemoteFile?>(null) }
    var progress by remember { mutableStateOf<TransferProgress?>(null) }
    var transferJob by remember { mutableStateOf<Job?>(null) }
    val cancelFlag = remember { AtomicBoolean(false) }
    val busy = loading || transferJob?.isActive == true

    fun reportError(e: Exception) {
        model.report(when (e) {
            is SshManager.TransferCancelled -> R.string.transfer_cancelled
            is SshManager.DestinationExists -> R.string.destination_exists
            is SshManager.FolderNotEmpty -> R.string.folder_not_empty
            else -> R.string.transfer_failed
        })
    }
    fun load(target: String) {
        if (loading) return
        loading = true
        scope.launch {
            try {
                val result = model.ssh.list(id, target)
                if (path != result.first) { query = ""; search = false }
                path = result.first; entries = result.second
            }
            catch (_: Exception) { model.report(R.string.operation_failed) }
            finally { loading = false }
        }
    }
    fun throttled(name: String, total: Long, uploading: Boolean, queued: Int): (Long, Long) -> Unit {
        var last = 0L
        progress = TransferProgress(name, 0, total, uploading = uploading, queued = queued)
        return { done, expected ->
            val now = System.currentTimeMillis()
            if (now - last >= 120 || (expected > 0 && done >= expected)) {
                last = now
                progress = progress?.copy(name = name, transferred = done, total = expected, queued = queued)
                    ?: TransferProgress(name, done, expected, uploading = uploading, queued = queued)
            }
        }
    }
    suspend fun copyTree(entry: RemoteFile, target: String) {
        if (!entry.directory) {
            model.ssh.copyRemote(id, entry.path, target, entry.size,
                throttled(entry.name, entry.size, true, 0)) { cancelFlag.get() }
            return
        }
        model.ssh.mkdir(id, target)
        val children = model.ssh.list(id, entry.path).second
        for (child in children) {
            if (cancelFlag.get()) throw SshManager.TransferCancelled()
            copyTree(child, target.trimEnd('/') + "/" + child.name)
        }
    }
    fun startTransfer(block: suspend () -> Unit) {
        cancelFlag.set(false)
        transferJob = scope.launch {
            try { block(); model.report(R.string.transfer_done) }
            catch (e: Exception) { reportError(e) }
            finally { progress = null; transferJob = null; load(path) }
        }
    }
    LaunchedEffect(id) { load(".") }

    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val file = download; download = null
        if (uri != null && file != null) startTransfer {
            try {
                withContext(Dispatchers.IO) {
                    val stream = resolver.openOutputStream(uri, "wt") ?: error("No stream")
                    stream.use { model.ssh.download(id, file.path, it, file.size,
                        throttled(file.name, file.size, false, 0)) { cancelFlag.get() } }
                }
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) } // remove partial download
                throw e
            }
        }
    }
    val openFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val destination = path
            startTransfer {
                uris.forEachIndexed { index, uri ->
                    if (cancelFlag.get()) throw SshManager.TransferCancelled()
                    val (name, size) = withContext(Dispatchers.IO) {
                        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
                            if (it.moveToFirst()) it.getString(0) to (if (it.isNull(1)) 0L else it.getLong(1)) else null
                        } ?: error("No filename")
                    }
                    require(validFilename(name))
                    withContext(Dispatchers.IO) {
                        val stream = resolver.openInputStream(uri) ?: error("No stream")
                        stream.use { model.ssh.upload(id, destination.trimEnd('/') + "/" + name, it, size,
                            throttled(name, size, true, uris.size - index - 1)) { cancelFlag.get() } }
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Ltr {
                    LazyRow(Modifier.weight(1f), state = trailState, verticalAlignment = Alignment.CenterVertically) {
                        items(crumbs, key = { it.second }) { (name, destination) ->
                            TextButton({ load(destination) }, enabled = !busy, contentPadding = PaddingValues(horizontal = 7.dp)) {
                                if (name == "/") Icon(Icons.Outlined.Folder, tr(R.string.remote_path), modifier = Modifier.size(18.dp))
                                else Icon(Icons.Outlined.ChevronRight, null, modifier = Modifier.size(16.dp))
                                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 170.dp))
                            }
                        }
                    }
                }
                Text(matches.size.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton({ search = !search; query = "" }) {
                    Icon(if (search) Icons.Outlined.Close else Icons.Outlined.Search, tr(R.string.search_files))
                }
            }
        }
        if (search) OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text(tr(R.string.search_files)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(onClick = { load(path.trimEnd('/').substringBeforeLast('/', "").ifBlank { "/" }) }, enabled = !busy) { Icon(Icons.Outlined.DriveFolderUpload, tr(R.string.parent_directory)) }
            FilledTonalIconButton(onClick = { load(path) }, enabled = !busy) { Icon(Icons.Outlined.Refresh, tr(R.string.refresh)) }
            FilledTonalIconButton(onClick = { folder = true }, enabled = !busy) { Icon(Icons.Outlined.CreateNewFolder, tr(R.string.new_folder)) }
            Button(onClick = { openFiles.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Upload, null); Spacer(Modifier.width(5.dp)); Text(tr(R.string.upload))
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        progress?.let { p ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (p.uploading) Icons.Outlined.Upload else Icons.Outlined.Download, null)
                        Column(Modifier.weight(1f)) {
                            Text((if (p.uploading) tr(R.string.uploading) else tr(R.string.downloading)) + " • " + p.name,
                                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val speed = p.bytesPerSecond(); val eta = p.etaSeconds()
                            val size = TransferFormat.bytes(p.transferred) +
                                if (p.total > 0) " / " + TransferFormat.bytes(p.total) else ""
                            Text(size +
                                (if (speed > 0) " • ${TransferFormat.bytes(speed)}/s" else "") +
                                (if (eta != null && eta > 0) " • ${TransferFormat.duration(eta)}" else "") +
                                (if (p.queued > 0) " • ${p.queued} " + tr(R.string.queued_files) else ""),
                                style = MaterialTheme.typography.bodySmall)
                        }
                        if (p.total > 0) Text("${p.percent}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    if (p.total > 0) LinearProgressIndicator(progress = { p.fraction }, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { cancelFlag.set(true) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Close, null); Spacer(Modifier.width(6.dp)); Text(tr(R.string.cancel_transfer))
                    }
                }
            }
        }
        LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(matches, key = { it.path }) { entry ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.combinedClickable(enabled = !busy,
                        onClick = { if (entry.directory) load(entry.path) else { download = entry; saveFile.launch(entry.name) } },
                        onLongClick = { actions = entry })) {
                    ListLine(if (entry.directory) Icons.Outlined.Folder else Icons.Outlined.InsertDriveFile, entry.name,
                        if (entry.directory) null else TransferFormat.bytes(entry.size)) {
                        IconButton(onClick = { actions = entry }, enabled = !busy) { Icon(Icons.Outlined.MoreVert, tr(R.string.file_actions)) }
                    }
                }
            }
            if (matches.isEmpty() && !busy) item { EmptyState(Icons.Outlined.Folder, tr(if (query.isBlank()) R.string.no_items else R.string.no_results)) }
        }
    }

    actions?.let { entry ->
        AlertDialog(onDismissRequest = { actions = null }, title = { Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { actions = null; destinationFor = entry to true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.ContentCopy, null); Spacer(Modifier.width(10.dp)); Text(tr(R.string.copy), Modifier.weight(1f))
                }
                TextButton(onClick = { actions = null; destinationFor = entry to false }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.DriveFileMove, null); Spacer(Modifier.width(10.dp)); Text(tr(R.string.move), Modifier.weight(1f))
                }
                TextButton(onClick = { actions = null; renameFor = entry }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.DriveFileRenameOutline, null); Spacer(Modifier.width(10.dp)); Text(tr(R.string.rename), Modifier.weight(1f))
                }
                TextButton(onClick = { actions = null; deleteFor = entry }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error); Spacer(Modifier.width(10.dp))
                    Text(tr(R.string.delete), Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                }
            } },
            confirmButton = { TextButton(onClick = { actions = null }) { Text(tr(R.string.cancel)) } })
    }
    destinationFor?.let { (entry, copy) ->
        var target by remember(entry, copy) { mutableStateOf(
            path.trimEnd('/') + "/" + if (copy) entry.name + "-copy" else entry.name) }
        AlertDialog(onDismissRequest = { destinationFor = null },
            title = { Text(tr(if (copy) R.string.copy_file else R.string.move_file)) },
            text = { Ltr { OutlinedTextField(target, { target = it }, label = { Text(tr(R.string.destination_path)) },
                singleLine = true, modifier = Modifier.fillMaxWidth()) } },
            confirmButton = { Button(onClick = {
                val destination = target.trim(); destinationFor = null
                if (copy) startTransfer { copyTree(entry, destination) }
                else startTransfer { model.ssh.moveRemote(id, entry.path, destination) }
            }, enabled = target.isNotBlank() && target.trim() != entry.path) { Text(tr(if (copy) R.string.copy else R.string.move)) } },
            dismissButton = { TextButton(onClick = { destinationFor = null }) { Text(tr(R.string.cancel)) } })
    }
    renameFor?.let { entry ->
        var name by remember(entry) { mutableStateOf(entry.name) }
        val normalized = RemoteRename.normalized(name)
        val valid = RemoteRename.isValid(name)
        val unchanged = normalized == entry.name
        AlertDialog(onDismissRequest = { renameFor = null },
            title = { Text(tr(R.string.rename)) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(name, { name = it }, label = { Text(tr(R.string.new_name)) },
                    singleLine = true, isError = name.isNotEmpty() && !valid,
                    supportingText = if (name.isNotEmpty() && !valid) ({ Text(tr(R.string.invalid_name)) }) else null,
                    modifier = Modifier.fillMaxWidth())
            } },
            confirmButton = { Button(onClick = {
                renameFor = null; loading = true; scope.launch {
                    try {
                        model.ssh.renameRemote(id, entry.path, normalized)
                        model.report(R.string.success)
                    } catch (e: Exception) {
                        model.report(if (e is SshManager.DestinationExists) R.string.name_exists
                            else R.string.operation_failed)
                    } finally { loading = false }; load(path)
                }
            }, enabled = valid && !unchanged && !busy) { Text(tr(R.string.rename)) } },
            dismissButton = { TextButton(onClick = { renameFor = null }) { Text(tr(R.string.cancel)) } })
    }
    deleteFor?.let { entry ->
        ConfirmDialog(tr(R.string.delete), tr(R.string.delete_remote_warning) + "\n" + entry.name,
            { deleteFor = null },
            { deleteFor = null; startTransfer { model.ssh.deleteRemote(id, entry.path, entry.directory) } },
            tr(R.string.delete))
    }
    if (folder) {
        var name by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { folder = false }, title = { Text(tr(R.string.new_folder)) },
            text = { OutlinedTextField(name, { name = it }, label = { Text(tr(R.string.folder_name)) }, singleLine = true) },
            confirmButton = { Button(onClick = {
                folder = false; loading = true; scope.launch {
                    try { model.ssh.mkdir(id, path.trimEnd('/') + "/" + name); model.report(R.string.success) }
                    catch (_: Exception) { model.report(R.string.operation_failed) } finally { loading = false }; load(path)
                }
            }, enabled = validFilename(name)) { Text(tr(R.string.save)) } },
            dismissButton = { TextButton(onClick = { folder = false }) { Text(tr(R.string.cancel)) } })
    }
}
private fun validFilename(name: String) = RemoteRename.isValid(name)
