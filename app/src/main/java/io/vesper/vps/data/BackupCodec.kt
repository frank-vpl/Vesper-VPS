package io.vesper.vps.data

import io.vesper.vps.domain.Vault
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** No extraction to disk: a single encrypted entry with a strict size limit. */
object BackupCodec {
    private const val ENTRY = "vesper-v1.enc"
    private val MAGIC = "VESPER-BACKUP-1".toByteArray(Charsets.US_ASCII)
    private const val SALT = 16
    private const val MAX = VaultCodec.MAX_BYTES + 1024

    fun write(vault: Vault, password: CharArray, output: OutputStream) {
        require(password.size >= 12)
        val salt = Crypto.salt()
        val header = MAGIC + salt
        val plain = VaultCodec.encode(vault.copy(events = emptyList()))
        try {
            require(plain.size <= VaultCodec.MAX_BYTES)
            val payload = Crypto.seal(Crypto.backupKey(password, salt), plain, header)
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry(ENTRY))
                zip.write(header); zip.write(payload); zip.closeEntry()
            }
        } finally { plain.fill(0) }
    }

    fun read(password: CharArray, input: InputStream): Vault {
        val payload = ZipInputStream(input).use { zip ->
            val entry = zip.nextEntry
            require(entry != null && !entry.isDirectory && entry.name == ENTRY)
            val bytes = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var count: Int
            while (zip.read(buffer).also { count = it } != -1) {
                require(bytes.size() + count <= MAX)
                bytes.write(buffer, 0, count)
            }
            zip.closeEntry()
            require(zip.nextEntry == null)
            bytes.toByteArray()
        }
        require(payload.size > MAGIC.size + SALT + 28)
        require(payload.copyOfRange(0, MAGIC.size).contentEquals(MAGIC))
        val headerEnd = MAGIC.size + SALT
        val salt = payload.copyOfRange(MAGIC.size, headerEnd)
        val plain = Crypto.open(Crypto.backupKey(password, salt),
            payload.copyOfRange(headerEnd, payload.size), payload.copyOfRange(0, headerEnd))
        return try {
            // Imported host keys must be verified again on the receiving device.
            VaultCodec.decode(plain).copy(pins = emptyList(), events = emptyList())
        } finally { plain.fill(0) }
    }
}
