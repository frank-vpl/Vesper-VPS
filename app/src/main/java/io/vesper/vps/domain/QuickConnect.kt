package io.vesper.vps.domain

import java.net.URI

/** Parse only SSH endpoints; never execute the pasted text as a command. */
object QuickConnect {
    private val syntax = Regex("""^(?:ssh\s+)?([^\s@]+)@([^\s]+)(?:\s+-p\s+(\d{1,5}))?$""", RegexOption.IGNORE_CASE)

    fun parse(input: String): Host? = runCatching {
        val raw = input.trim()
        val host = if (raw.startsWith("ssh://", ignoreCase = true)) {
            val uri = URI(raw)
            require(uri.scheme.equals("ssh", true) && uri.rawQuery == null && uri.rawFragment == null &&
                (uri.path.isNullOrEmpty() || uri.path == "/"))
            val user = requireNotNull(uri.userInfo)
            require(':' !in user)
            val address = requireNotNull(uri.host).removePrefix("[").removeSuffix("]")
            Host(name = address, address = address, user = user, port = if (uri.port == -1) 22 else uri.port)
        } else {
            val match = requireNotNull(syntax.matchEntire(raw))
            val user = match.groupValues[1]
            val address = match.groupValues[2].removePrefix("[").removeSuffix("]")
            require(':' !in user && ';' !in address && '`' !in address && '|' !in address && '&' !in address)
            Host(name = address, address = address, user = user, port = match.groupValues[3].ifEmpty { "22" }.toInt())
        }
        require(host.valid())
        host
    }.getOrNull()
}
