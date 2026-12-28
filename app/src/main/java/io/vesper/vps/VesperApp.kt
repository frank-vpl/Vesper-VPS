package io.vesper.vps

import android.app.Application
import io.vesper.vps.data.EncryptedVaultRepository
import io.vesper.vps.ssh.SshManager
import kotlinx.coroutines.*

class VesperApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var vault: EncryptedVaultRepository
        private set
    lateinit var ssh: SshManager
        private set

    override fun onCreate() {
        super.onCreate()
        vault = EncryptedVaultRepository(this, appScope)
        ssh = SshManager(this, vault, appScope)
    }
}
