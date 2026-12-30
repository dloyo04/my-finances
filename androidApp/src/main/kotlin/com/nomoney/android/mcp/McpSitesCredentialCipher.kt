package com.nomoney.android.mcp

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.URI
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Never include bearer or device key in logs, state snapshots, or string representations. */
internal class McpSitesCredentials private constructor(
    val origin: String,
    val bearer: String,
    val deviceKey: String,
) {
    override fun toString(): String = "McpSitesCredentials(redacted)"

    companion object {
        fun create(url: String, bearer: String, deviceKey: String): McpSitesCredentials {
            val service = bearer.trim()
            val device = deviceKey.trim()
            require(service.length in 1..4096 && service.all { it in '!'..'~' })
            require(device.length in 32..512 && device.all { it in '!'..'~' })
            return McpSitesCredentials(validateOrigin(url), service, device)
        }

        fun validateOrigin(raw: String): String {
            val uri = runCatching { URI(raw.trim()) }.getOrElse { throw IllegalArgumentException("Invalid Site URL") }
            val host = uri.host?.lowercase()
            require(uri.scheme == "https" && host != null && host.endsWith(".chatgpt.site"))
            require(uri.userInfo == null && uri.port == -1 && uri.query == null && uri.fragment == null)
            require(uri.path.isNullOrEmpty() || uri.path == "/")
            require(host.length <= 253)
            return "https://$host"
        }
    }
}

/** Versioned authenticated envelope; the Android adapter supplies its non-exportable Keystore key. */
internal object McpSitesCredentialCipher {
    private const val VERSION: Byte = 1
    private const val IV_SIZE = 12
    private const val TAG_BITS = 128
    internal const val MAX_FILE_BYTES = 16_384
    private val aad = "nomoney/sites-credentials/v1".toByteArray(Charsets.UTF_8)

    fun encrypt(value: McpSitesCredentials, key: SecretKey): ByteArray {
        val payload = ByteArrayOutputStream().use { bytes ->
            DataOutputStream(bytes).use { output ->
                output.writeUTF(value.origin)
                output.writeUTF(value.bearer)
                output.writeUTF(value.deviceKey)
            }
            bytes.toByteArray()
        }
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            // Android Keystore supplies the random IV; never reuse or specify an encryption IV.
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.updateAAD(aad)
            val iv = cipher.iv
            require(iv.size == IV_SIZE)
            return byteArrayOf(VERSION) + iv + cipher.doFinal(payload)
        } finally {
            payload.fill(0)
        }
    }

    fun decrypt(envelope: ByteArray, key: SecretKey): McpSitesCredentials {
        require(envelope.size in (1 + IV_SIZE + TAG_BITS / 8)..MAX_FILE_BYTES)
        require(envelope[0] == VERSION)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, envelope.copyOfRange(1, 1 + IV_SIZE)))
        cipher.updateAAD(aad)
        val plain = cipher.doFinal(envelope, 1 + IV_SIZE, envelope.size - 1 - IV_SIZE)
        try {
            return DataInputStream(ByteArrayInputStream(plain)).use { input ->
                val value = McpSitesCredentials.create(input.readUTF(), input.readUTF(), input.readUTF())
                require(input.read() == -1)
                value
            }
        } finally {
            plain.fill(0)
        }
    }
}

/** Interfaces keep the credential lifecycle testable without depending on the Android provider. */
internal interface McpSitesEncryptedFile {
    fun read(): ByteArray?
    fun write(bytes: ByteArray)
    fun erase()
}

internal interface McpSitesKeyAccess {
    fun existing(): SecretKey?
    fun create(): SecretKey
    fun erase()
}

internal class McpSitesCredentialVault(
    private val file: McpSitesEncryptedFile,
    private val keys: McpSitesKeyAccess,
) {
    fun load(): McpSitesCredentials? {
        val envelope = file.read() ?: return null
        val key = requireNotNull(keys.existing()) { "Saved credentials unavailable" }
        return McpSitesCredentialCipher.decrypt(envelope, key)
    }

    fun save(credentials: McpSitesCredentials) {
        val key = keys.existing() ?: keys.create()
        file.write(McpSitesCredentialCipher.encrypt(credentials, key))
    }

    fun forget() {
        // Crypto-erase first so a leftover encrypted file cannot be decrypted.
        keys.erase()
        file.erase()
    }
}
