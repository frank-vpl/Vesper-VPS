package io.vesper.vps.domain

/** Display-only address masking for lists. The real address is unchanged in storage, edit forms and connections. */
object AddressMask {
    fun mask(address: String): String {
        val value = address.trim().removePrefix("[").removeSuffix("]")
        val ipv4 = value.split('.')
        if (ipv4.size == 4 && ipv4.all { part -> part.isNotEmpty() && part.all(Char::isDigit) && part.toIntOrNull() in 0..255 }) {
            return "*****.${ipv4.last()}"
        }
        if (':' in value) {
            val last = value.substringAfterLast(':').ifBlank { "****" }
            return "****:****:$last"
        }
        val labels = value.split('.').filter { it.isNotBlank() }
        return if (labels.size >= 2) "*****.${labels.last()}" else "*****"
    }
    fun endpoint(endpoint: String): String {
        val port = endpoint.substringAfterLast(':', "")
        val host = endpoint.removeSuffix(":$port")
        return if (port.isNotEmpty() && port.all(Char::isDigit)) "${mask(host)}:$port" else mask(endpoint)
    }
}
