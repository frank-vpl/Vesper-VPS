package io.vesper.vps.domain

import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

enum class Os(val display: String, val mark: String, val color: Long) {
    UBUNTU("Ubuntu", "U", 0xFFE95420), DEBIAN("Debian", "D", 0xFFD70A53),
    FEDORA("Fedora", "f", 0xFF3C6EB4), CENTOS("CentOS", "C", 0xFF932279),
    ROCKY("Rocky Linux", "R", 0xFF10B981), ALMA("AlmaLinux", "A", 0xFFEB5D38),
    RHEL("Red Hat", "RH", 0xFFEE0000), ARCH("Arch Linux", "▲", 0xFF1793D1),
    ALPINE("Alpine Linux", "A", 0xFF0D597F), OPENSUSE("openSUSE", "S", 0xFF73BA25),
    KALI("Kali Linux", "K", 0xFF557C94), MINT("Linux Mint", "M", 0xFF87CF3E),
    ORACLE("Oracle Linux", "O", 0xFFF80000), AMAZON("Amazon Linux", "a", 0xFFF59E0B),
    GENTOO("Gentoo", "G", 0xFF9675B4), NIXOS("NixOS", "N", 0xFF5277C3),
    FREEBSD("FreeBSD", "B", 0xFFAB2B28), OPENBSD("OpenBSD", "O", 0xFFE4B52E),
    WINDOWS("Windows", "⊞", 0xFF0078D4), MACOS("macOS", "⌘", 0xFF8794AC),
    ANDROID("Android", "A", 0xFF3DDC84), ROUTER("Router / network", "⇄", 0xFF7758C5),
    LINUX("Linux", "L", 0xFFE6A832), OTHER("Other / unknown", "›_", 0xFF607D8B)
}
enum class Auth { PASSWORD, PRIVATE_KEY }
enum class Appearance { DARK, LIGHT, SYSTEM }
data class Host(
    val id: String = newId(),
    val name: String = "",
    val address: String = "",
    val port: Int = 22,
    val user: String = "root",
    val os: Os = Os.LINUX,
    val group: String = "",
    val credentialId: String? = null,
    val favorite: Boolean = false,
    val notes: String = "",
    val lastUsed: Long = 0
) {
    val endpoint: String get() = "${address.lowercase()}:$port"
    fun label(hideIp: Boolean) = if (hideIp && name.equals(address, ignoreCase = true)) AddressMask.mask(address) else name
    val displayAddress: String get() = displayAddress(false)
    fun displayAddress(hideIp: Boolean): String {
        val shown = if (hideIp) AddressMask.mask(address) else if (':' in address) "[$address]" else address
        return "$user@$shown:$port"
    }
    fun valid() = id.isNotBlank() && name.isNotBlank() && address.isNotBlank() &&
        address.none { it.isWhitespace() || it == '/' || it == '@' || it.isISOControl() } &&
        user.isNotBlank() && user.none { it.isWhitespace() || it.isISOControl() } && port in 1..65535
}
data class Credential(
    val id: String = newId(),
    val name: String = "",
    val type: Auth = Auth.PASSWORD,
    val secret: String = "",
    val passphrase: String = "",
    val publicKey: String = ""
)
data class Snippet(val id: String = newId(), val name: String = "", val command: String = "")
data class HostPin(val endpoint: String, val key: String, val fingerprint: String)
data class Event(val time: Long, val host: String, val kind: String)
data class Preferences(
    val appearance: Appearance = Appearance.DARK,
    val language: String = "en",
    val reconnect: Boolean = true,
    val keepAlive: Boolean = true,
    val lowPower: Boolean = false,
    val secureScreen: Boolean = true,
    val fontSize: Int = 11,
    val palette: TerminalPalette = TerminalPalette.VESPER_DARK,
    val hideIp: Boolean = true,
    val autocomplete: Boolean = true
)
data class Vault(
    val hosts: List<Host> = emptyList(),
    val credentials: List<Credential> = emptyList(),
    val snippets: List<Snippet> = listOf(
        Snippet(name = "System uptime", command = "uptime"),
        Snippet(name = "Disk usage", command = "df -h"),
        Snippet(name = "Memory usage", command = "free -h"),
        Snippet(name = "OS information", command = "cat /etc/os-release")
    ),
    val groups: List<String> = emptyList(),
    val pins: List<HostPin> = emptyList(),
    val events: List<Event> = emptyList(),
    val preferences: Preferences = Preferences()
)
enum class ConnectionState { CONNECTING, CONNECTED, WAITING, RECONNECTING, TRUST_REQUIRED, ERROR, CLOSED }
/** Strings sent to UI must never expose credentials or raw transport errors. */
enum class Failure { NONE, NETWORK, AUTHENTICATION, HOST_CHANGED, PROTOCOL, CLOSED }
data class TrustRequest(val endpoint: String, val key: String, val fingerprint: String)
data class TerminalSession(
    val id: String, val host: Host, val state: ConnectionState = ConnectionState.CONNECTING,
    val failure: Failure = Failure.NONE, val attempt: Int = 0,
    val trust: TrustRequest? = null, val forwards: List<Forward> = emptyList()
)
data class Forward(val localPort: Int, val remoteHost: String, val remotePort: Int)
data class RemoteFile(val name: String, val path: String, val directory: Boolean, val size: Long, val modified: Long)
data class ServerMetrics(val uptime: String, val memory: String, val disk: String, val os: String, val load: String)
