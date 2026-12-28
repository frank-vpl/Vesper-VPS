package io.vesper.vps.ssh

import com.jcraft.jsch.JSch
import com.jcraft.jsch.KeyPair
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** Generates a portable RSA identity on the IO dispatcher; the vault encrypts it at rest. */
object KeyGenerator {
    suspend fun generateRsa(): Pair<String, String> = withContext(Dispatchers.IO) {
        val key = KeyPair.genKeyPair(JSch(), KeyPair.RSA, 3072)
        try {
            val privateOut = ByteArrayOutputStream()
            val publicOut = ByteArrayOutputStream()
            key.writePrivateKey(privateOut)
            key.writePublicKey(publicOut, "vesper-vps")
            privateOut.toString("UTF-8") to publicOut.toString("UTF-8").trim()
        } finally { key.dispose() }
    }
}
