package io.vesper.vps.ssh

import android.util.Base64
import com.jcraft.jsch.HostKey
import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.UserInfo
import io.vesper.vps.domain.HostPin
import io.vesper.vps.domain.TrustRequest
import java.security.MessageDigest

internal class StrictHostKeys(
    private val endpoint: String,
    private val pin: HostPin?
) : HostKeyRepository {
    @Volatile var observed: TrustRequest? = null
        private set
    @Volatile var changed = false
        private set

    override fun check(host: String, key: ByteArray): Int {
        val encoded = Base64.encodeToString(key, Base64.NO_WRAP)
        val digest = MessageDigest.getInstance("SHA-256").digest(key)
        val fingerprint = "SHA256:" + Base64.encodeToString(digest, Base64.NO_WRAP or Base64.NO_PADDING)
        observed = TrustRequest(endpoint, encoded, fingerprint)
        return when {
            pin == null -> HostKeyRepository.NOT_INCLUDED
            MessageDigest.isEqual(pin.key.toByteArray(), encoded.toByteArray()) -> HostKeyRepository.OK
            else -> { changed = true; HostKeyRepository.CHANGED }
        }
    }
    // The transport cannot persist or change a pin; only an explicit user decision can.
    override fun add(hostkey: HostKey, ui: UserInfo?) = Unit
    override fun remove(host: String, type: String?) = Unit
    override fun remove(host: String, type: String?, key: ByteArray?) = Unit
    override fun getKnownHostsRepositoryID(): String = "Vesper verified keys"
    override fun getHostKey(): Array<HostKey> = emptyArray()
    override fun getHostKey(host: String?, type: String?): Array<HostKey> = emptyArray()
}
