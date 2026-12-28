package io.vesper.vps.ssh

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.jcraft.jsch.*
import io.vesper.vps.data.VaultRepository
import io.vesper.vps.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.InputStream
import java.io.OutputStream
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

class SshManager(context: Context, private val vault: VaultRepository, private val scope: CoroutineScope) {
    private val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val _sessions = MutableStateFlow<List<TerminalSession>>(emptyList())
    val sessions = _sessions.asStateFlow()
    private val runtime = ConcurrentHashMap<String, Runtime>()

    private class Runtime(val credential: Credential, lowPower: Boolean) {
        var job: Job? = null
        @Volatile var session: Session? = null
        @Volatile var shell: ChannelShell? = null
        @Volatile var output: OutputStream? = null
        @Volatile var approval: CompletableDeferred<Boolean>? = null
        @Volatile var closed = false
        val writeLock = Mutex()
        val buffer = TerminalBuffer(if (lowPower) 600 else 1500)
    }

    fun open(host: Host, credential: Credential): String {
        require(host.valid() && credential.secret.isNotEmpty())
        require(runtime.size < (if (vault.state.value.preferences.lowPower) 4 else 12)) { "Session limit reached" }
        val id = newId()
        val running = Runtime(credential, vault.state.value.preferences.lowPower)
        runtime[id] = running
        _sessions.update { it + TerminalSession(id, host) }
        running.job = scope.launch(Dispatchers.IO) { run(id, host, running) }
        return id
    }

    private fun update(id: String, transform: (TerminalSession) -> TerminalSession) {
        _sessions.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    private fun online(): Boolean {
        val caps = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
        // VPNs/LAN-only networks can provide SSH without validated public internet.
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }

    private suspend fun run(id: String, host: Host, rt: Runtime) {
        var attempt = 0
        try {
            while (currentCoroutineContext().isActive && !rt.closed) {
                if (!online()) {
                    if (!vault.state.value.preferences.reconnect) {
                        update(id) { it.copy(state = ConnectionState.ERROR, failure = Failure.NETWORK) }; break
                    }
                    update(id) { it.copy(state = ConnectionState.WAITING, failure = Failure.NETWORK) }
                    while (currentCoroutineContext().isActive && !online()) delay(1200)
                }
                update(id) { it.copy(state = if (attempt == 0) ConnectionState.CONNECTING else ConnectionState.RECONNECTING,
                    attempt = attempt, trust = null, failure = Failure.NONE, forwards = emptyList()) }
                val keys = StrictHostKeys(host.endpoint, vault.state.value.pins.firstOrNull { it.endpoint == host.endpoint })
                var failure = Failure.NETWORK
                try {
                    val jsch = JSch().apply {
                        hostKeyRepository = keys
                        if (rt.credential.type == Auth.PRIVATE_KEY) {
                            val key = rt.credential.secret.toByteArray()
                            val pass = rt.credential.passphrase.takeIf { it.isNotEmpty() }?.toByteArray()
                            try { addIdentity("vesper", key, null, pass) }
                            finally { key.fill(0); pass?.fill(0) }
                        }
                    }
                    val session = jsch.getSession(host.user, host.address, host.port).apply {
                        setConfig("StrictHostKeyChecking", "yes")
                        setConfig("PreferredAuthentications", if (rt.credential.type == Auth.PASSWORD) "password,keyboard-interactive" else "publickey")
                        if (rt.credential.type == Auth.PASSWORD) setPassword(rt.credential.secret)
                        val prefs = vault.state.value.preferences
                        if (prefs.keepAlive) { setServerAliveInterval(if (prefs.lowPower) 30_000 else 15_000); setServerAliveCountMax(3) }
                        timeout = 40_000
                    }
                    rt.session = session
                    session.connect(12_000)
                    if (rt.closed) break
                    val shell = session.openChannel("shell") as ChannelShell
                    rt.shell = shell
                    shell.setPtyType("xterm", 80, 24, 0, 0)
                    val input = shell.inputStream
                    rt.output = shell.outputStream
                    shell.connect(10_000)
                    rt.buffer.append("\r\n[ SSH connected ]\r\n")
                    update(id) { it.copy(state = ConnectionState.CONNECTED, text = rt.buffer.snapshot(), failure = Failure.NONE, attempt = 0) }
                    record(host, "CONNECTED")
                    attempt = 0
                    val reader = InputStreamReader(input, Charsets.UTF_8)
                    val chars = CharArray(4096)
                    var dirty = false
                    var last = 0L
                    while (currentCoroutineContext().isActive && !rt.closed && session.isConnected) {
                        if (reader.ready()) {
                            val n = reader.read(chars)
                            if (n < 0) break
                            rt.buffer.append(String(chars, 0, n))
                            dirty = true
                        } else if (shell.isClosed) break else delay(if (vault.state.value.preferences.lowPower) 65 else 30)
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (dirty && now - last >= (if (vault.state.value.preferences.lowPower) 140 else 70)) {
                            update(id) { it.copy(text = rt.buffer.snapshot()) }; last = now; dirty = false
                        }
                    }
                    if (dirty) update(id) { it.copy(text = rt.buffer.snapshot()) }
                    if (rt.closed || (shell.isClosed && shell.exitStatus >= 0)) {
                        update(id) { it.copy(state = ConnectionState.CLOSED, failure = Failure.CLOSED) }
                        break
                    }
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    if (keys.changed) {
                        update(id) { it.copy(state = ConnectionState.ERROR, failure = Failure.HOST_CHANGED) }
                        break
                    }
                    val observed = keys.observed
                    if (observed != null && vault.state.value.pins.none { it.endpoint == host.endpoint }) {
                        val approval = CompletableDeferred<Boolean>()
                        rt.approval = approval
                        update(id) { it.copy(state = ConnectionState.TRUST_REQUIRED, trust = observed) }
                        if (!approval.await()) {
                            update(id) { it.copy(state = ConnectionState.CLOSED, trust = null, failure = Failure.CLOSED) }
                            break
                        }
                        vault.mutate { v ->
                            val current = v.pins.firstOrNull { it.endpoint == observed.endpoint }
                            check(current == null || current.key == observed.key) { "Conflicting host identity" }
                            if (current != null) v else v.copy(pins = v.pins +
                                HostPin(observed.endpoint, observed.key, observed.fingerprint))
                        }
                        rt.approval = null
                        continue
                    }
                    val message = e.message.orEmpty().lowercase()
                    failure = when {
                        "auth" in message || "privatekey" in message || "invalid private" in message || "passphrase" in message -> Failure.AUTHENTICATION
                        "algorithm" in message || "hostkey" in message || "verify" in message -> Failure.PROTOCOL
                        e is JSchException || e is java.io.IOException -> Failure.NETWORK
                        else -> Failure.PROTOCOL
                    }
                } finally {
                    rt.output = null
                    runCatching { rt.shell?.disconnect() }
                    runCatching { rt.session?.disconnect() }
                    rt.shell = null; rt.session = null
                    update(id) { it.copy(forwards = emptyList()) }
                }
                if (rt.closed) break
                record(host, "DISCONNECTED")
                if (failure != Failure.NETWORK || !vault.state.value.preferences.reconnect || attempt >= 8) {
                    update(id) { it.copy(state = ConnectionState.ERROR, failure = failure) }; break
                }
                attempt++
                rt.buffer.append("\r\n[ Connection interrupted; reconnecting ]\r\n")
                update(id) { it.copy(state = ConnectionState.RECONNECTING, failure = failure,
                    text = rt.buffer.snapshot(), attempt = attempt) }
                delay(backoff(attempt) + Random.nextLong(0, 500))
            }
        } catch (_: CancellationException) {
            // Explicit close owns removal from the visible list.
        } catch (_: Exception) {
            update(id) { it.copy(state = ConnectionState.ERROR, failure = Failure.PROTOCOL, trust = null) }
        } finally {
            rt.closed = true
            runCatching { rt.shell?.disconnect() }; runCatching { rt.session?.disconnect() }
        }
    }

    fun decideTrust(id: String, accepted: Boolean) { runtime[id]?.approval?.complete(accepted) }

    fun close(id: String) {
        val rt = runtime.remove(id)
        _sessions.update { it.filterNot { session -> session.id == id } }
        if (rt != null) {
            rt.closed = true
            rt.approval?.complete(false)
            rt.job?.cancel()
            scope.launch(Dispatchers.IO) { runCatching { rt.shell?.disconnect() }; runCatching { rt.session?.disconnect() } }
        }
    }
    fun closeAll() = _sessions.value.map { it.id }.forEach(::close)

    fun clear(id: String) {
        runtime[id]?.buffer?.clear()
        update(id) { it.copy(text = "") }
    }

    suspend fun send(id: String, text: String) = withContext(Dispatchers.IO) {
        val rt = runtime[id] ?: error("No active session")
        val stream = rt.output ?: error("Session disconnected")
        rt.writeLock.withLock {
            check(rt.session?.isConnected == true)
            stream.write(text.toByteArray(Charsets.UTF_8)); stream.flush()
        }
    }

    fun resize(id: String, columns: Int, rows: Int) {
        scope.launch(Dispatchers.IO) {
            runCatching { runtime[id]?.shell?.setPtySize(columns.coerceIn(20, 300), rows.coerceIn(8, 120), 0, 0) }
        }
    }

    private fun session(id: String): Session =
        runtime[id]?.session?.takeIf { it.isConnected } ?: error("Session disconnected")

    private suspend fun <T> sftp(id: String, action: (ChannelSftp) -> T): T = withContext(Dispatchers.IO) {
        val channel = session(id).openChannel("sftp") as ChannelSftp
        try { channel.connect(10_000); action(channel) } finally { channel.disconnect() }
    }

    suspend fun list(id: String, path: String): Pair<String, List<RemoteFile>> = sftp(id) { channel ->
        val dir = channel.realpath(path)
        val entries = channel.ls(dir).filterIsInstance<ChannelSftp.LsEntry>()
            .filterNot { it.filename == "." || it.filename == ".." }
            .map { e -> RemoteFile(e.filename, dir.trimEnd('/') + "/" + e.filename, e.attrs.isDir,
                e.attrs.size, e.attrs.mTime.toLong() * 1000) }
            .sortedWith(compareByDescending<RemoteFile> { it.directory }.thenBy { it.name.lowercase() })
        dir to entries
    }
    class TransferCancelled : Exception("Transfer cancelled")
    class DestinationExists : Exception("Destination already exists")
    class FolderNotEmpty : Exception("Folder is not empty")

    private fun monitor(total: Long, onProgress: (Long, Long) -> Unit, isCancelled: () -> Boolean) =
        object : SftpProgressMonitor {
            private var done = 0L
            private var expected = total
            override fun init(op: Int, src: String?, dest: String?, max: Long) {
                if (expected <= 0 && max > 0) expected = max
                onProgress(0, expected)
            }
            override fun count(bytes: Long): Boolean {
                done += bytes
                onProgress(done, expected)
                return !isCancelled()
            }
            override fun end() { onProgress(if (expected > 0) expected else done, expected) }
        }

    private fun requireAbsent(ch: ChannelSftp, target: String) {
        try { ch.lstat(target); throw DestinationExists() }
        catch (e: SftpException) { if (e.id != ChannelSftp.SSH_FX_NO_SUCH_FILE) throw e }
    }

    private fun removePartial(id: String, ch: ChannelSftp, target: String) {
        // The destination did not exist before this transfer, so removing it only removes our partial file.
        if (runCatching { ch.rm(target) }.isSuccess) return
        runCatching {
            val cleanup = session(id).openChannel("sftp") as ChannelSftp
            try { cleanup.connect(10_000); cleanup.rm(target) } finally { cleanup.disconnect() }
        }
    }

    suspend fun download(id: String, source: String, output: OutputStream, total: Long = 0,
        onProgress: (Long, Long) -> Unit = { _, _ -> }, isCancelled: () -> Boolean = { false }) =
        sftp(id) { ch ->
            try { ch.get(source, output, monitor(total, onProgress, isCancelled)) }
            catch (e: Exception) { if (isCancelled()) throw TransferCancelled() else throw e }
        }

    suspend fun upload(id: String, target: String, input: InputStream, total: Long = 0,
        onProgress: (Long, Long) -> Unit = { _, _ -> }, isCancelled: () -> Boolean = { false }) = sftp(id) { ch ->
        // Never overwrite an existing remote file implicitly.
        requireAbsent(ch, target)
        try { ch.put(input, target, monitor(total, onProgress, isCancelled)) }
        catch (e: Exception) {
            removePartial(id, ch, target)
            if (isCancelled()) throw TransferCancelled() else throw e
        }
    }

    /** Same-server copy streamed through two SFTP channels, with the same progress/cancel as upload. */
    suspend fun copyRemote(id: String, source: String, target: String, total: Long,
        onProgress: (Long, Long) -> Unit = { _, _ -> }, isCancelled: () -> Boolean = { false }) = withContext(Dispatchers.IO) {
        val reader = session(id).openChannel("sftp") as ChannelSftp
        val writer = session(id).openChannel("sftp") as ChannelSftp
        try {
            reader.connect(10_000); writer.connect(10_000)
            requireAbsent(writer, target)
            try {
                reader.get(source).use { input -> writer.put(input, target, monitor(total, onProgress, isCancelled)) }
            } catch (e: Exception) {
                removePartial(id, writer, target)
                if (isCancelled()) throw TransferCancelled() else throw e
            }
        } finally { writer.disconnect(); reader.disconnect() }
    }

    suspend fun moveRemote(id: String, source: String, target: String) = sftp(id) { ch ->
        requireAbsent(ch, target)
        ch.rename(source, target)
    }

    suspend fun deleteRemote(id: String, path: String, directory: Boolean) = sftp(id) { ch ->
        if (!directory) ch.rm(path) else {
            val children = ch.ls(path).filterIsInstance<ChannelSftp.LsEntry>()
                .any { it.filename != "." && it.filename != ".." }
            if (children) throw FolderNotEmpty()
            ch.rmdir(path)
        }
    }

    suspend fun mkdir(id: String, path: String) = sftp(id) { it.mkdir(path) }

    suspend fun addForward(id: String, local: Int, remote: String, port: Int) = withContext(Dispatchers.IO) {
        require(local in 1024..65535 && port in 1..65535 && remote.isNotBlank())
        session(id).setPortForwardingL("127.0.0.1", local, remote, port)
        update(id) { it.copy(forwards = it.forwards + Forward(local, remote, port)) }
    }
    suspend fun removeForward(id: String, local: Int) = withContext(Dispatchers.IO) {
        session(id).delPortForwardingL("127.0.0.1", local)
        update(id) { it.copy(forwards = it.forwards.filterNot { f -> f.localPort == local }) }
    }

    suspend fun metrics(id: String): ServerMetrics {
        val uptime = exec(id, "uptime -p")
        val memory = exec(id, "free -m | awk '/^Mem:/ {print \$3 \" / \" \$2 \" MiB\"}'")
        val disk = exec(id, "df -h / | awk 'NR==2 {print \$3 \" / \" \$2 \" (\" \$5 \")\"}'")
        val os = exec(id, "uname -srm")
        val load = exec(id, "cat /proc/loadavg | cut -d' ' -f1-3")
        return ServerMetrics(uptime, memory, disk, os, load)
    }

    private suspend fun exec(id: String, command: String): String = withContext(Dispatchers.IO) {
        val ch = session(id).openChannel("exec") as ChannelExec
        try {
            ch.setCommand(command)
            val input = ch.inputStream
            ch.connect(8_000)
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            val deadline = android.os.SystemClock.elapsedRealtime() + 8_000
            while (android.os.SystemClock.elapsedRealtime() < deadline) {
                if (input.available() > 0) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    if (out.size() + n > 32_768) error("Output limit")
                    out.write(buffer, 0, n)
                } else if (ch.isClosed) break else delay(50)
            }
            check(ch.isClosed && ch.exitStatus == 0) { "Metric not supported" }
            String(out.toByteArray(), Charsets.UTF_8).trim().ifBlank { "—" }
        } finally { ch.disconnect() }
    }

    private suspend fun record(host: Host, kind: String) {
        runCatching {
            vault.mutate { it.copy(events = (it.events + Event(System.currentTimeMillis(), host.name, kind)).takeLast(250),
                hosts = if (kind == "CONNECTED") it.hosts.map { h -> if (h.id == host.id) h.copy(lastUsed = System.currentTimeMillis()) else h } else it.hosts) }
        }
    }

    companion object {
        internal fun backoff(attempt: Int): Long = (1000L shl (attempt - 1).coerceIn(0, 5)).coerceAtMost(30_000)
    }
}
