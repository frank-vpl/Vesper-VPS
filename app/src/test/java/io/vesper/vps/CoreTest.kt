package io.vesper.vps

import io.vesper.vps.data.BackupCodec
import io.vesper.vps.data.VaultCodec
import io.vesper.vps.domain.*
import io.vesper.vps.ssh.TerminalBuffer
import io.vesper.vps.ssh.SshManager
import io.vesper.vps.ssh.KeyGenerator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class CoreTest {
    @Test fun versionedVaultRoundTrip() {
        val c = Credential(name = "Test identity", secret = "not-a-real-password")
        val host = Host(name = "Test", address = "example.invalid", credentialId = c.id, os = Os.DEBIAN)
        val v = Vault(hosts = listOf(host), credentials = listOf(c), preferences = Preferences(language = "fa"))
        assertEquals(v, VaultCodec.decode(VaultCodec.encode(v)))
    }
    @Test fun malformedHostRejected() {
        val v = Vault(hosts = listOf(Host(name = "Bad", address = "example.invalid", port = 0)))
        assertThrows(IllegalArgumentException::class.java) { VaultCodec.decode(VaultCodec.encode(v)) }
    }
    @Test fun duplicatesRejected() {
        val h = Host(name = "Host", address = "example.invalid")
        assertThrows(IllegalArgumentException::class.java) { VaultCodec.decode(VaultCodec.encode(Vault(hosts = listOf(h, h)))) }
    }
    @Test fun backupRoundTripAndWrongPassphrase() {
        val c = Credential(name = "Test", secret = "fixture-secret")
        val original = Vault(credentials = listOf(c), hosts = listOf(Host(name = "Host", address = "example.invalid", credentialId = c.id)),
            pins = listOf(HostPin("example.invalid:22", "key", "fingerprint")))
        val output = ByteArrayOutputStream()
        BackupCodec.write(original, "a-long-test-password".toCharArray(), output)
        val encrypted = output.toByteArray()
        assertFalse(String(encrypted, Charsets.ISO_8859_1).contains("fixture-secret"))
        assertEquals(original.copy(pins = emptyList()), BackupCodec.read("a-long-test-password".toCharArray(), ByteArrayInputStream(encrypted)))
        assertThrows(Exception::class.java) { BackupCodec.read("wrong-password-here".toCharArray(), ByteArrayInputStream(encrypted)) }
    }
    @Test fun terminalHandlesSplitAnsiAndCr() {
        val buffer = TerminalBuffer()
        buffer.append("hello\rbye\u001b[")
        buffer.append("K\n\u001b[32mworld\u001b[0m")
        assertEquals("bye\nworld", buffer.snapshot())
    }
    @Test fun terminalBounded() {
        val buffer = TerminalBuffer(3, 10)
        buffer.append("one\ntwo\nthree\nfour\nfive")
        assertEquals("three\nfour\nfive", buffer.snapshot())
    }
    @Test fun quickConnectParsesAndRejectsShellSyntax() {
        val h = QuickConnect.parse("ssh admin@example.invalid -p 2222")
        assertEquals(2222, h?.port)
        assertEquals("admin", h?.user)
        assertEquals("2001:db8::1", QuickConnect.parse("ssh://user@[2001:db8::1]:22")?.address)
        assertNull(QuickConnect.parse("ssh admin@example.invalid; ls"))
        assertNull(QuickConnect.parse("ssh admin@example.invalid -p 0"))
    }
    @Test fun generatedRsaIdentityIsParseable() = runBlocking {
        val (privateKey, publicKey) = KeyGenerator.generateRsa()
        assertTrue(privateKey.contains("PRIVATE KEY"))
        assertTrue(publicKey.startsWith("ssh-rsa "))
        val jsch = com.jcraft.jsch.JSch()
        jsch.addIdentity("test", privateKey.toByteArray(), null, null)
        assertTrue(jsch.identityNames.contains("test"))
    }
    @Test fun backoffBounded() {
        assertEquals(1000L, SshManager.backoff(1))
        assertEquals(8000L, SshManager.backoff(4))
        assertEquals(30_000L, SshManager.backoff(100))
    }
}
