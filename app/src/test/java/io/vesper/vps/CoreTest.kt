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
    @Test fun groupPickerSearchCreateAndPreserveCurrent() {
        val groups = GroupPicker.available(listOf("VIP", "Production"), listOf("vip", "Staging"), "Archive")
        assertEquals(listOf("Archive", "Production", "Staging", "VIP"), groups)
        assertEquals(listOf("Production"), GroupPicker.matching(groups, "prod"))
        assertEquals(groups, GroupPicker.matching(groups, "  "))
        assertTrue(GroupPicker.canCreate(groups, "New team"))
        assertFalse(GroupPicker.canCreate(groups, " vip "))
        assertFalse(GroupPicker.canCreate(groups, "  "))
    }
    @Test fun metricsRegressionSuite() { MetricsChecks.verify() }
    @Test fun terminalRegressionSuite() { TerminalChecks.main(emptyArray()) }
    @Test fun commandPreferenceMigration() {
        val disabled = Vault(preferences = Preferences(autocomplete = false))
        val encoded = VaultCodec.encode(disabled)
        assertFalse(VaultCodec.decode(encoded).preferences.autocomplete)
        val old = org.json.JSONObject(String(encoded, Charsets.UTF_8))
        old.getJSONObject("preferences").remove("autocomplete")
        assertTrue(VaultCodec.decode(old.toString().toByteArray()).preferences.autocomplete)
    }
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

class Vesper020Test {
    @Test fun defaultUsernameIsRoot() {
        assertEquals("root", Host(name = "H", address = "example.invalid").user)
    }
    @Test fun allFunctionAndControlKeysHaveSequences() {
        assertEquals("\u001bOP", TerminalKeys.sequence("F1"))
        assertEquals("\u001b[21~", TerminalKeys.sequence("F10"))
        assertEquals("\u001b[24~", TerminalKeys.sequence("F12"))
        assertEquals("\u001b[1;5A", TerminalKeys.sequence("↑", ctrl = true))
        assertEquals("\u001b[3;3~", TerminalKeys.sequence("Del", alt = true))
        assertEquals("\u0003", TerminalKeys.sequence("^C"))
        assertEquals("\t", TerminalKeys.sequence("^I"))
        assertEquals("\u000b", TerminalKeys.sequence("^K"))
        assertEquals("\t", TerminalKeys.sequence("i", ctrl = true))
        assertEquals("\u000b", TerminalKeys.sequence("k", ctrl = true))
        assertEquals("\u001bc", TerminalKeys.sequence("c", alt = true))
        assertEquals("!", TerminalKeys.sequence("1", shift = true))
        assertEquals(12, TerminalKeys.functionKeys.size)
        assertEquals(26, TerminalKeys.controlLetters.size)
        assertTrue(TerminalKeys.symbols.map { it.label }.containsAll(listOf("|", "\\", "{", "}", "\"", "'")))
    }
    @Test fun savedPasswordCreatesUpdatesAndClearsDedicatedCredential() {
        val host = Host(name = "H", address = "example.invalid")
        val created = io.vesper.vps.data.HostPassword.apply(Vault(), host, "first-secret", false)
        val savedHost = created.hosts.single()
        assertEquals("first-secret", created.credentials.single().secret)
        assertEquals(created.credentials.single().id, savedHost.credentialId)
        val updated = io.vesper.vps.data.HostPassword.apply(created, savedHost, "second-secret", false)
        assertEquals(1, updated.credentials.size)
        assertEquals("second-secret", updated.credentials.single().secret)
        val cleared = io.vesper.vps.data.HostPassword.apply(updated, updated.hosts.single(), null, true)
        assertTrue(cleared.credentials.isEmpty())
        assertNull(cleared.hosts.single().credentialId)
    }
    @Test fun savedPasswordNeverMutatesSharedCredential() {
        val shared = Credential(name = "Shared", secret = "shared-secret")
        val a = Host(name = "A", address = "a.example.invalid", credentialId = shared.id)
        val b = Host(name = "B", address = "b.example.invalid", credentialId = shared.id)
        val result = io.vesper.vps.data.HostPassword.apply(Vault(hosts = listOf(a, b), credentials = listOf(shared)), a, "a-secret", false)
        assertEquals("shared-secret", result.credentials.first { it.id == shared.id }.secret)
        assertEquals(2, result.credentials.size)
        assertEquals(shared.id, result.hosts.first { it.id == b.id }.credentialId)
    }
    @Test fun transferProgressMath() {
        val p = TransferProgress("f.bin", transferred = 512, total = 1024, startedAtMillis = 1000)
        assertEquals(50, p.percent)
        assertEquals(512L, p.bytesPerSecond(2000))
        assertEquals(1L, p.etaSeconds(2000))
        assertEquals("1.0 KiB", TransferFormat.bytes(1024))
        assertEquals("1m 5s", TransferFormat.duration(65))
    }
    @Test fun themesCoverDarkLightAndLegacyMigration() {
        assertTrue(TerminalPalette.entries.size >= 40)
        assertTrue(TerminalPalette.entries.any { it.isLight })
        assertTrue(TerminalPalette.entries.any { !it.isLight })
        assertEquals(TerminalPalette.MINT, TerminalPalette.fromName("MINT"))
        assertEquals(TerminalPalette.VESPER_DARK, TerminalPalette.fromName("UNKNOWN"))
    }
}

class AddressMaskTest {
    @Test fun masksIpv4Ipv6AndHostname() {
        assertEquals("*****.89", AddressMask.mask("203.0.113.89"))
        assertEquals("****:****:1", AddressMask.mask("2001:db8::1"))
        assertEquals("*****.example", AddressMask.mask("server.example"))
        assertEquals("*****.89:22", AddressMask.endpoint("203.0.113.89:22"))
        assertTrue(Preferences().hideIp)
        val host = Host(name = "H", address = "203.0.113.89")
        assertEquals("root@*****.89:22", host.displayAddress(true))
        assertEquals("root@203.0.113.89:22", host.displayAddress(false))
    }
}

class FullScreenTerminalTest {
    @Test fun applicationCursorModeAndShortcuts() {
        assertEquals("\u001bOA", TerminalKeys.sequence("↑", application = true))
        assertEquals("\u001b[1;5A", TerminalKeys.sequence("↑", ctrl = true, application = true))
        assertEquals("\u001b[Z", TerminalKeys.sequence("Shift+Tab"))
        assertEquals("\u0018\u0018", TerminalKeys.sequence("^XX"))
        assertEquals("\u0000", TerminalKeys.sequence("Space", ctrl = true))
        assertEquals("\u001f", TerminalKeys.sequence("^_"))
        assertEquals("\u007f", TerminalKeys.sequence("Backspace"))
    }
    @Test fun quickConnectAliasesRespectAddressMasking() {
        val quick = requireNotNull(QuickConnect.parse("ssh admin@203.0.113.89"))
        assertEquals("*****.89", quick.label(true))
        assertEquals("203.0.113.89", quick.label(false))
        assertEquals("Northstar", quick.copy(name = "Northstar").label(true))
    }
}

class RemoteRenameTest {
    @Test fun renameKeepsParentDirectory() {
        assertEquals("/home/user/new.txt", RemoteRename.targetPath("/home/user/old.txt", " new.txt "))
        assertEquals("/renamed", RemoteRename.targetPath("/folder", "renamed"))
        assertEquals("/home/user/.hidden-new", RemoteRename.targetPath("/home/user/.hidden", ".hidden-new"))
    }
    @Test fun renameRejectsBlankSeparatorsAndDotNames() {
        assertFalse(RemoteRename.isValid(""))
        assertFalse(RemoteRename.isValid("   "))
        assertFalse(RemoteRename.isValid("."))
        assertFalse(RemoteRename.isValid(".."))
        assertFalse(RemoteRename.isValid("a/b"))
        assertFalse(RemoteRename.isValid("a\\b"))
        assertFalse(RemoteRename.isValid("a\u0000b"))
        assertTrue(RemoteRename.isValid("report 2026.txt"))
        assertThrows(IllegalArgumentException::class.java) {
            RemoteRename.targetPath("/home/user/old.txt", "../escape")
        }
    }
}
