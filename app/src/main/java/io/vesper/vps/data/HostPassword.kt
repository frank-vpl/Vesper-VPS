package io.vesper.vps.data

import io.vesper.vps.domain.*

/**
 * Applies the optional password typed in the host editor.
 * The password itself lives only inside the encrypted vault as a Credential;
 * a shared credential is never mutated for one host.
 */
object HostPassword {
    fun apply(vault: Vault, host: Host, password: String?, clear: Boolean): Vault {
        require(host.valid())
        val hosts = vault.hosts.filterNot { it.id == host.id }
        val current = vault.credentials.firstOrNull { it.id == host.credentialId }
        val shared = current != null && vault.hosts.any { it.id != host.id && it.credentialId == current.id }
        if (clear) {
            val credentials = if (current != null && !shared) vault.credentials.filterNot { it.id == current.id } else vault.credentials
            return vault.copy(hosts = hosts + host.copy(credentialId = null), credentials = credentials)
        }
        if (password.isNullOrEmpty()) return vault.copy(hosts = hosts + host)
        val credential = if (current != null && current.type == Auth.PASSWORD && !shared) {
            current.copy(name = host.name, secret = password, passphrase = "", publicKey = "")
        } else {
            Credential(name = host.name, type = Auth.PASSWORD, secret = password)
        }
        val credentials = vault.credentials.filterNot { it.id == credential.id } + credential
        return vault.copy(hosts = hosts + host.copy(credentialId = credential.id), credentials = credentials)
    }
}
