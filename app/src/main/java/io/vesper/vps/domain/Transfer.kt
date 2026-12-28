package io.vesper.vps.domain

import java.util.Locale
import kotlin.math.roundToInt

/** Pure SFTP transfer progress math shared by upload and download UI. */
data class TransferProgress(
    val name: String,
    val transferred: Long = 0,
    val total: Long = 0,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val uploading: Boolean = true,
    val queued: Int = 0
) {
    val percent: Int get() = if (total <= 0) 0 else ((transferred.coerceIn(0, total) * 100.0) / total).roundToInt()
    val fraction: Float get() = if (total <= 0) 0f else (transferred.toFloat() / total).coerceIn(0f, 1f)
    fun bytesPerSecond(nowMillis: Long = System.currentTimeMillis()): Long {
        val elapsed = (nowMillis - startedAtMillis).coerceAtLeast(1)
        return transferred * 1000 / elapsed
    }
    fun etaSeconds(nowMillis: Long = System.currentTimeMillis()): Long? {
        val speed = bytesPerSecond(nowMillis)
        if (speed <= 0 || total <= transferred) return if (total in 1..transferred) 0 else null
        return (total - transferred + speed - 1) / speed
    }
}

object TransferFormat {
    fun bytes(size: Long): String {
        val value = size.coerceAtLeast(0)
        return when {
            value >= 1024L * 1024 * 1024 -> String.format(Locale.ROOT, "%.1f GiB", value / 1073741824.0)
            value >= 1024L * 1024 -> String.format(Locale.ROOT, "%.1f MiB", value / 1048576.0)
            value >= 1024 -> String.format(Locale.ROOT, "%.1f KiB", value / 1024.0)
            else -> "$value B"
        }
    }
    fun duration(seconds: Long): String = when {
        seconds < 60 -> "${seconds}s"
        seconds < 3600 -> "${seconds / 60}m ${seconds % 60}s"
        else -> "${seconds / 3600}h ${(seconds % 3600) / 60}m"
    }
}

/**
 * Pure validation and target-path rules for renaming one remote file or folder.
 *
 * Rename changes only the final path component: separators are rejected, so a
 * rename can never silently become a move to another directory.
 */
object RemoteRename {
    fun normalized(name: String): String = name.trim()

    fun isValid(name: String): Boolean {
        val value = normalized(name)
        return value.isNotBlank() && value !in setOf(".", "..") &&
            value.none { it == '/' || it == '\\' || it.isISOControl() }
    }

    fun targetPath(sourcePath: String, newName: String): String {
        require(isValid(newName)) { "Invalid remote name" }
        val parent = sourcePath.trimEnd('/').substringBeforeLast('/', "")
        return if (parent.isBlank()) "/" + normalized(newName)
        else parent + "/" + normalized(newName)
    }
}
