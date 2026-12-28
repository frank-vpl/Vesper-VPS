package io.vesper.vps.data

import android.content.Context
import android.util.AtomicFile
import io.vesper.vps.domain.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

interface VaultRepository {
    val state: StateFlow<Vault>
    val ready: StateFlow<Boolean>
    val unavailable: StateFlow<Boolean>
    suspend fun mutate(transform: (Vault) -> Vault)
}

class EncryptedVaultRepository(context: Context, scope: CoroutineScope) : VaultRepository {
    private val file = AtomicFile(File(context.filesDir, "vault.v1"))
    private val aad = "vesper-local-v1".toByteArray()
    private val lock = Mutex()
    private val loaded = CompletableDeferred<Unit>()
    private val _state = MutableStateFlow(Vault())
    private val _ready = MutableStateFlow(false)
    private val _unavailable = MutableStateFlow(false)
    override val state = _state.asStateFlow()
    override val ready = _ready.asStateFlow()
    override val unavailable = _unavailable.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) {
            try {
                if (file.baseFile.exists() || File(file.baseFile.path + ".bak").exists()) {
                    require(file.baseFile.length() <= VaultCodec.MAX_BYTES + 1024)
                    val plain = Crypto.open(Crypto.deviceKey(), file.readFully(), aad)
                    try { _state.value = VaultCodec.decode(plain) } finally { plain.fill(0) }
                }
            } catch (_: Exception) {
                // A broken or inaccessible vault is never silently replaced.
                _unavailable.value = true
            } finally { _ready.value = true; loaded.complete(Unit) }
        }
    }

    override suspend fun mutate(transform: (Vault) -> Vault) {
        loaded.await()
        withContext(Dispatchers.IO) {
            lock.withLock {
                check(!_unavailable.value) { "Vault unavailable" }
                val next = transform(_state.value)
                val plain = VaultCodec.encode(next)
                val encrypted = try {
                    require(plain.size <= VaultCodec.MAX_BYTES)
                    VaultCodec.decode(plain) // Validate before committing.
                    Crypto.seal(Crypto.deviceKey(), plain, aad)
                } finally { plain.fill(0) }
                val stream = file.startWrite()
                try { stream.write(encrypted); file.finishWrite(stream) }
                catch (e: Exception) { file.failWrite(stream); throw e }
                _state.value = next
            }
        }
    }
}
