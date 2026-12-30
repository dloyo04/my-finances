package com.nomoney.android.mcp

import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class McpSitesCredentialCipherTest {
    @get:Rule val temp = TemporaryFolder()
    private fun key() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private fun credentials() = McpSitesCredentials.create(
        "https://private.chatgpt.site/", "fictional_service_token_1234", "fictional_device_key_12345678901234567890",
    )

    @Test
    fun roundTripWithNewCipherInstanceAndNoPlaintext() {
        val secret = key()
        val original = credentials()
        val first = McpSitesCredentialCipher.encrypt(original, secret)
        val second = McpSitesCredentialCipher.encrypt(original, secret)
        assertFalse(first.contentEquals(second))
        val text = first.toString(Charsets.ISO_8859_1)
        listOf(original.origin, original.bearer, original.deviceKey).forEach { assertFalse(text.contains(it)) }
        val restored = McpSitesCredentialCipher.decrypt(first, secret)
        assertEquals(original.origin, restored.origin)
        assertEquals(original.bearer, restored.bearer)
        assertEquals(original.deviceKey, restored.deviceKey)
        assertFalse(original.toString().contains(original.bearer))
        assertFalse(original.toString().contains(original.deviceKey))
    }

    @Test
    fun tamperedTruncatedAndWrongKeyFailClosed() {
        val secret = key()
        val encrypted = McpSitesCredentialCipher.encrypt(credentials(), secret)
        val tampered = encrypted.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 1).toByte() }
        assertTrue(runCatching { McpSitesCredentialCipher.decrypt(tampered, secret) }.isFailure)
        assertTrue(runCatching { McpSitesCredentialCipher.decrypt(encrypted.copyOf(8), secret) }.isFailure)
        assertTrue(runCatching { McpSitesCredentialCipher.decrypt(encrypted, key()) }.isFailure)
        assertTrue(runCatching { McpSitesCredentialCipher.decrypt(encrypted + 1.toByte(), secret) }.isFailure)
    }

    @Test
    fun rejectsNonSiteOriginAndHeaderInjection() {
        listOf("http://private.chatgpt.site", "https://private.chatgpt.site.evil.test",
            "https://user@private.chatgpt.site", "https://private.chatgpt.site/a",
            "https://private.chatgpt.site:443").forEach {
            assertTrue(runCatching { McpSitesCredentials.create(it, credentials().bearer, credentials().deviceKey) }.isFailure)
        }
        assertTrue(runCatching {
            McpSitesCredentials.create(credentials().origin, "secret\r\nX-evil: injected", credentials().deviceKey)
        }.isFailure)
        assertTrue(runCatching {
            McpSitesCredentials.create(credentials().origin, credentials().bearer, "short")
        }.isFailure)
    }

    @Test
    fun restoresAfterVaultRecreationAndForgetRemovesKeyAndCiphertext() {
        val path = temp.root.resolve("test.enc")
        var storedKey: SecretKey? = null
        val keys = object : McpSitesKeyAccess {
            override fun existing() = storedKey
            override fun create() = key().also { storedKey = it }
            override fun erase() { storedKey = null }
        }
        fun vault() = McpSitesCredentialVault(object : McpSitesEncryptedFile {
            override fun read() = path.takeIf { it.isFile }?.readBytes()
            override fun write(bytes: ByteArray) { path.writeBytes(bytes) }
            override fun erase() { check(path.delete() || !path.exists()) }
        }, keys)
        assertEquals(null, vault().load())
        vault().save(credentials())
        val ciphertext = path.readBytes()
        assertEquals(credentials().deviceKey, vault().load()?.deviceKey)
        vault().forget()
        assertEquals(null, storedKey)
        assertFalse(path.exists())
        assertEquals(null, vault().load())
        // Simulate a leftover/restored copy: the absent key makes it inaccessible.
        path.writeBytes(ciphertext)
        assertTrue(runCatching { vault().load() }.isFailure)
    }
}
