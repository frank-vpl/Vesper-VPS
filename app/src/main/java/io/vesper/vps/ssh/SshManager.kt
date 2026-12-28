package io.vesper.vps.ssh

import android.content.Context
import android.os.SystemClock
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
        val exit = ShellExit()
        val terminal = TerminalFeed(if (lowPower) 600 else 1500)
        val resizeLock = Mutex()
    }

    // A terminal frame never invalidates Fleet, notifications or other sessions.
    class TerminalFeed(limit: Int) {
        val buffer = TerminalBuffer(limit)
        @Volatile var reading = false
        private val revision = MutableStateFlow(0L)
        val changes = revision.asStateFlow()
        fun invalidate() { revision.update { it + 1L } }
        fun append(text: String) { buffer.append(text); invalidate() }
    }

    fun terminal(id: String): TerminalFeed? = runtime[id]?.terminal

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
                    val buffer = rt.terminal.buffer
                    shell.setPtyType("xterm-256color", buffer.columns(), buffer.rows(), 0, 0)
                    val input = shell.inputStream
                    rt.output = shell.outputStream
                    shell.connect(10_000)
                    rt.exit.reset()
                    buffer.newShell()
                    rt.terminal.invalidate()
                    update(id) { it.copy(state = ConnectionState.CONNECTED, failure = Failure.NONE, attempt = 0) }
                    record(host, "CONNECTED")
                    attempt = 0
                    // Blocking UTF-8 reads on IO wake on input or channel close. The visible
                    // terminal conflates refreshes independently of network packet size.
                    val reader = InputStreamReader(input, Charsets.UTF_8)
                    val chars = CharArray(4096)
                    var streamEnded = false
                    try {
                        while (currentCoroutineContext().isActive && !rt.closed) {
                            val n = reader.read(chars)
                            if (n < 0) { streamEnded = true; break }
                            if (n > 0) rt.terminal.append(String(chars, 0, n))
                        }
                    } catch (_: java.io.IOException) {
                        // A closed channel may wake a piped reader with an exception.
                    }
                    rt.output = null
                    if (rt.closed) break
                    // EOF may precede the exit-status packet. JSch also tears down channels
                    // just before flipping Session.isConnected on a transport failure.
                    if (shell.exitStatus == -1) delay(350)
                    if (rt.exit.finished(shell.exitStatus, session.isConnected,
                            streamEnded || shell.isEOF || shell.isClosed, SystemClock.elapsedRealtime())) {
                        rt.closed = true
                        runtime.remove(id, rt)
                        _sessions.update { sessions -> sessions.filterNot { it.id == id } }
                        record(host, "DISCONNECTED")
                        break
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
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
                rt.terminal.buffer.newShell()
                rt.terminal.append("\r\n[ Connection interrupted ]\r\n")
                update(id) { it.copy(state = ConnectionState.RECONNECTING, failure = failure,
                    attempt = attempt) }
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
        terminal(id)?.apply { buffer.clear(); invalidate() }
    }

    suspend fun send(id: String, text: String, expected: CommandHistory.Prompt? = null) {
        val rt = runtime[id] ?: error("No active session")
        val stream = rt.output ?: error("Session disconnected")
        // Acquire in UI event order, before dispatch. A reconnect must never
        // receive a key queued against an earlier shell.
        rt.writeLock.withLock {
            withContext(Dispatchers.IO) {
                if (rt.terminal.reading) return@withContext
                check(!rt.closed && rt.output === stream && rt.shell?.isConnected == true)
                if (expected != null) {
                    if (!vault.state.value.preferences.autocomplete || !expected.same(rt.terminal.buffer.prompt())) return@withContext
                    check(text.none(Char::isISOControl))
                }
                rt.exit.sent(text, SystemClock.elapsedRealtime())
                stream.write(text.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
        }
    }

    fun resize(id: String, columns: Int, rows: Int) {
        val rt = runtime[id] ?: return
        val width = columns.coerceIn(2, 512)
        val height = rows.coerceIn(1, 256)
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            rt.resizeLock.withLock {
                withContext(Dispatchers.IO) {
                    if (rt.closed && runtime[id] !== rt) return@withContext
                    rt.terminal.buffer.resize(width, height)
                    rt.terminal.invalidate()
                    runCatching { rt.shell?.takeIf { it.isConnected }?.setPtySize(width, height, 0, 0) }
                }
            }
        }
    }

    private fun session(id: String): Session =
        runtime[id]?.session?.takeIf { it.isConnected } ?: error("Session disconnected")

    private suspend fun <T> sftp(id: String, action: (ChannelSftp) -> T): T = withContext(Dispatchers.IO) {
        val channel = session(id).openChannel("sftp") as ChannelSftp
        try { channel.connect(10_000); action(channel) } finally { channel.disconnect() }
    }

    /** Read a bounded tail of regular history files without executing a shell command. */
    suspend fun commandHistory(id: String): CommandHistory {
        val history = CommandHistory()
        if (!vault.state.value.preferences.autocomplete) return history
        val job = currentCoroutineContext().job
        try {
            sftp(id) { ch ->
                val paths = listOf(".bash_history", ".zsh_history", ".ash_history", ".sh_history",
                    ".local/share/fish/fish_history")
                val files = paths.mapNotNull { path ->
                    if (!job.isActive || !vault.state.value.preferences.autocomplete) return@sftp
                    try {
                        val attrs = ch.lstat(path)
                        if (attrs.isReg && attrs.size > 0) path to attrs else null
                    } catch (_: SftpException) { null }
                }.sortedBy { it.second.mTime }
                for ((path, attrs) in files) {
                    if (!job.isActive || !vault.state.value.preferences.autocomplete) break
                    val offset = (attrs.size - CommandHistory.MAX_BYTES).coerceAtLeast(0L)
                    val bytes = ByteArray(CommandHistory.MAX_BYTES)
                    try {
                        var count = 0
                        ch.get(path, null, offset).use { stream ->
                            while (count < bytes.size && job.isActive) {
                                val n = stream.read(bytes, count, bytes.size - count)
                                if (n <= 0) break
                                count += n
                            }
                        }
                        if (job.isActive && vault.state.value.preferences.autocomplete)
                            history.read(String(bytes, 0, count, Charsets.UTF_8), offset > 0, path.endsWith("fish_history"))
                    } catch (_: SftpException) {
                        // Another file may still be readable.
                    } finally { bytes.fill(0) }
                }
            }
        } catch (cancelled: CancellationException) {
            history.clear()
            throw cancelled
        } catch (_: Exception) {
            // Servers without SFTP still support visible commands from this session.
        }
        if (!vault.state.value.preferences.autocomplete) history.clear()
        return history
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

    /** Rename one remote file or folder in place; an existing target is never overwritten. */
    suspend fun renameRemote(id: String, source: String, newName: String) = sftp(id) { ch ->
        val target = RemoteRename.targetPath(source, newName)
        if (target != source.trimEnd('/')) {
            requireAbsent(ch, target)
            ch.rename(source, target)
        }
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

    // One fixed script per refresh, issued on an exec channel independent of the interactive PTY.
    private val metricsCommand by lazy {
        val script = context.resources.openRawResource(io.vesper.vps.R.raw.server_metrics)
            .bufferedReader(Charsets.UTF_8).use { it.readText() }.replace("\r\n", "\n")
        "sh -c '" + script.replace("'", "'\\''") + "'"
    }

    suspend fun metrics(id: String): ServerMetrics = withContext(Dispatchers.IO) {
        ServerMetrics.parse(exec(id, metricsCommand))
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
            vault.mutate { it.copy(events = (it.events + Event(System.currentTimeMillis(), host.label(it.preferences.hideIp), kind)).takeLast(250),
                hosts = if (kind == "CONNECTED") it.hosts.map { h -> if (h.id == host.id) h.copy(lastUsed = System.currentTimeMillis()) else h } else it.hosts) }
        }
    }

    companion object {
        internal fun backoff(attempt: Int): Long = (1000L shl (attempt - 1).coerceIn(0, 5)).coerceAtMost(30_000)
    }
}
