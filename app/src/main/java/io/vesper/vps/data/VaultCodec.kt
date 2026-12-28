package io.vesper.vps.data

import io.vesper.vps.domain.*
import org.json.JSONArray
import org.json.JSONObject

/** Versioned, explicit schema shared by device storage and portable backups. */
object VaultCodec {
    fun encode(vault: Vault): ByteArray = JSONObject().apply {
        put("version", 1)
        put("hosts", array(vault.hosts) { h -> JSONObject().apply {
            put("id", h.id); put("name", h.name); put("address", h.address); put("port", h.port)
            put("user", h.user); put("os", h.os.name); put("group", h.group)
            put("credentialId", h.credentialId ?: JSONObject.NULL); put("favorite", h.favorite)
            put("notes", h.notes); put("lastUsed", h.lastUsed)
        } })
        put("credentials", array(vault.credentials) { c -> JSONObject().apply {
            put("id", c.id); put("name", c.name); put("type", c.type.name)
            put("secret", c.secret); put("passphrase", c.passphrase); put("publicKey", c.publicKey)
        } })
        put("groups", JSONArray(vault.groups))
        put("snippets", array(vault.snippets) { s -> JSONObject().apply {
            put("id", s.id); put("name", s.name); put("command", s.command)
        } })
        put("pins", array(vault.pins) { p -> JSONObject().apply {
            put("endpoint", p.endpoint); put("key", p.key); put("fingerprint", p.fingerprint)
        } })
        put("events", array(vault.events.takeLast(250)) { e -> JSONObject().apply {
            put("time", e.time); put("host", e.host); put("kind", e.kind)
        } })
        put("preferences", JSONObject().apply {
            val p = vault.preferences
            put("appearance", p.appearance.name); put("language", p.language)
            put("reconnect", p.reconnect); put("keepAlive", p.keepAlive); put("lowPower", p.lowPower)
            put("secureScreen", p.secureScreen); put("fontSize", p.fontSize); put("palette", p.palette.name); put("hideIp", p.hideIp)
            put("autocomplete", p.autocomplete)
        })
    }.toString().toByteArray(Charsets.UTF_8)

    fun decode(bytes: ByteArray): Vault {
        require(bytes.size <= MAX_BYTES)
        val root = JSONObject(String(bytes, Charsets.UTF_8))
        require(root.getInt("version") == 1) { "Unsupported vault version" }
        val preferences = root.getJSONObject("preferences")
        val creds = objects(root, "credentials", 2000) { j ->
            Credential(j.getString("id"), j.getString("name"), Auth.valueOf(j.getString("type")),
                j.getString("secret"), j.optString("passphrase"), j.optString("publicKey"))
        }
        val hosts = objects(root, "hosts", 5000) { j ->
            Host(j.getString("id"), j.getString("name"), j.getString("address"),
                j.getInt("port"), j.getString("user"), Os.valueOf(j.getString("os")),
                j.optString("group"), if (j.isNull("credentialId")) null else j.getString("credentialId"),
                j.optBoolean("favorite"), j.optString("notes"), j.optLong("lastUsed"))
        }
        val groups = root.getJSONArray("groups").let { a ->
            require(a.length() <= 5000)
            List(a.length()) { a.getString(it) }.distinct()
        }
        val snippets = objects(root, "snippets", 2000) { j ->
            Snippet(j.getString("id"), j.getString("name"), j.getString("command"))
        }
        val pins = objects(root, "pins", 10000) { j ->
            HostPin(j.getString("endpoint"), j.getString("key"), j.getString("fingerprint"))
        }
        val events = objects(root, "events", 250) { j ->
            Event(j.getLong("time"), j.getString("host"), j.getString("kind"))
        }
        val p = Preferences(Appearance.valueOf(preferences.getString("appearance")),
            preferences.optString("language", "en").takeIf { it in LANGUAGES } ?: "en",
            preferences.optBoolean("reconnect", true), preferences.optBoolean("keepAlive", true),
            preferences.optBoolean("lowPower"), preferences.optBoolean("secureScreen", true),
            preferences.optInt("fontSize", 13).coerceIn(10, 22),
            TerminalPalette.fromName(preferences.optString("palette", "VESPER_DARK")), preferences.optBoolean("hideIp", true),
            preferences.optBoolean("autocomplete", true))
        require(creds.all { it.id.isNotBlank() && it.name.isNotBlank() && it.secret.isNotEmpty() })
        require(creds.map { it.id }.distinct().size == creds.size)
        val ids = creds.map { it.id }.toSet()
        require(hosts.all { it.valid() && (it.credentialId == null || it.credentialId in ids) })
        require(hosts.map { it.id }.distinct().size == hosts.size)
        require(snippets.all { it.id.isNotBlank() && it.name.isNotBlank() && it.command.isNotBlank() })
        require(snippets.map { it.id }.distinct().size == snippets.size)
        require(pins.map { it.endpoint }.distinct().size == pins.size)
        return Vault(hosts, creds, snippets, groups, pins, events, p)
    }

    private fun <T> array(items: List<T>, encode: (T) -> JSONObject) =
        JSONArray().apply { items.forEach { put(encode(it)) } }

    private fun <T> objects(root: JSONObject, name: String, max: Int, read: (JSONObject) -> T): List<T> {
        val array = root.getJSONArray(name)
        require(array.length() <= max)
        return List(array.length()) { read(array.getJSONObject(it)) }
    }

    const val MAX_BYTES = 16 * 1024 * 1024
    val LANGUAGES = setOf("en", "ar", "fa", "zh", "ru", "tr", "de", "fr")
}
