package io.vesper.vps.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.vesper.vps.R
import io.vesper.vps.VesperApp
import io.vesper.vps.data.BackupCodec
import io.vesper.vps.data.HostPassword
import io.vesper.vps.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class VesperViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as VesperApp
    val vault = app.vault.state
    val ready = app.vault.ready
    val unavailable = app.vault.unavailable
    val ssh = app.ssh
    val sessions = ssh.sessions
    private val _notice = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val notice = _notice.asSharedFlow()
    val working = MutableStateFlow(false)

    fun report(message: Int) { _notice.tryEmit(message) }

    fun saveHost(host: Host, password: String? = null, clearPassword: Boolean = false) =
        write { v ->
            val saved = HostPassword.apply(v, host, password, clearPassword)
            val name = host.group.trim()
            if (name.isEmpty() || saved.groups.any { it.equals(name, true) }) saved
            else saved.copy(groups = (saved.groups + name).distinct().sorted())
        }
    fun deleteHost(id: String) = write { v -> v.copy(hosts = v.hosts.filterNot { it.id == id }) }
    fun favorite(host: Host) = write { v -> v.copy(hosts = v.hosts.map { if (it.id == host.id) it.copy(favorite = !it.favorite) else it }) }
    fun saveCredential(credential: Credential) = write { v ->
        require(credential.name.isNotBlank() && credential.secret.isNotEmpty())
        v.copy(credentials = v.credentials.filterNot { it.id == credential.id } + credential)
    }
    fun deleteCredential(id: String) = write { v -> v.copy(credentials = v.credentials.filterNot { it.id == id },
        hosts = v.hosts.map { if (it.credentialId == id) it.copy(credentialId = null) else it }) }
    fun saveSnippet(snippet: Snippet) = write { v ->
        require(snippet.name.isNotBlank() && snippet.command.isNotBlank())
        v.copy(snippets = if (v.snippets.any { it.id == snippet.id }) v.snippets.map { if (it.id == snippet.id) snippet else it } else v.snippets + snippet)
    }
    fun deleteSnippet(id: String) = write { v -> v.copy(snippets = v.snippets.filterNot { it.id == id }) }
    fun group(name: String) = write { v -> v.copy(groups = (v.groups + name.trim()).filter { it.isNotBlank() }.distinct()) }
    fun removeGroup(name: String) = write { v -> v.copy(groups = v.groups.filterNot { it == name }, hosts = v.hosts.map { if (it.group == name) it.copy(group = "") else it }) }
    fun forget(endpoint: String) = write { v -> v.copy(pins = v.pins.filterNot { it.endpoint == endpoint }) }
    fun preferences(change: (Preferences) -> Preferences) = write { v -> v.copy(preferences = change(v.preferences)) }
    fun clearHistory() = write { it.copy(events = emptyList()) }

    fun connect(host: Host, credential: Credential): String? = try { ssh.open(host, credential) }
    catch (_: Exception) { report(R.string.connection_unavailable); null }

    fun send(id: String, data: String, expected: io.vesper.vps.ssh.CommandHistory.Prompt? = null) {
        viewModelScope.launch { try { ssh.send(id, data, expected) } catch (_: Exception) { report(R.string.connection_unavailable) } }
    }

    fun backup(uri: Uri, password: String) = operation(R.string.backup_done) {
        val stream = app.contentResolver.openOutputStream(uri, "wt") ?: error("No output")
        val chars = password.toCharArray()
        try { stream.use { BackupCodec.write(vault.value, chars, it) } } finally { chars.fill(' ') }
    }
    fun restore(uri: Uri, password: String) = operation(R.string.restore_done) {
        val stream = app.contentResolver.openInputStream(uri) ?: error("No input")
        val chars = password.toCharArray()
        val restored = try { stream.use { BackupCodec.read(chars, it) } } finally { chars.fill(' ') }
        // Only a fully authenticated and valid backup can replace the existing vault.
        ssh.closeAll()
        app.vault.mutate { restored.copy(preferences = it.preferences) }
    }

    private fun write(transform: (Vault) -> Vault) {
        viewModelScope.launch {
            try { app.vault.mutate(transform) }
            catch (_: Exception) { report(R.string.save_failed) }
        }
    }
    private fun operation(success: Int, action: suspend () -> Unit) {
        if (working.value) return
        working.value = true
        viewModelScope.launch {
            try { withContext(Dispatchers.IO) { action() }; report(success) }
            catch (_: Exception) { report(R.string.operation_failed) }
            finally { working.value = false }
        }
    }
}
