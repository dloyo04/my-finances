package com.nomoney.security.android

import android.util.Base64
import com.nomoney.security.domain.EncryptedBackupEnvelope
import com.nomoney.security.port.BackupCryptoPort
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based AES-256-GCM encryption for portable JSON backups.
 * Uses PBKDF2-HMAC-SHA256 (210,000 iterations) + 16-byte salt + 12-byte random IV.
 */
class AndroidBackupCrypto : BackupCryptoPort {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }
    private val secureRandom = SecureRandom()

    override fun isEncrypted(payload: String): Boolean {
        val trimmed = payload.trimStart()
        if (!trimmed.startsWith("{")) return false
        return trimmed.contains("\"${EncryptedBackupEnvelope.FORMAT_ID}\"")
    }

    override fun encrypt(plainJson: String, passphrase: String): String {
        require(passphrase.isNotEmpty()) { "La contraseña no puede estar vacía." }
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val key = deriveKey(passphrase, salt, EncryptedBackupEnvelope.DEFAULT_ITERATIONS)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        val envelope = EncryptedBackupEnvelope(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            ciphertextBase64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP),
        )
        return json.encodeToString(envelope)
    }

    override fun decrypt(payload: String, passphrase: String): Result<String> = runCatching {
        require(passphrase.isNotEmpty()) { "Ingresa la contraseña del respaldo." }
        val envelope = json.decodeFromString<EncryptedBackupEnvelope>(payload)
        require(envelope.format == EncryptedBackupEnvelope.FORMAT_ID) {
            "Formato de respaldo cifrado no reconocido."
        }
        val salt = Base64.decode(envelope.saltBase64, Base64.NO_WRAP)
        val iv = Base64.decode(envelope.ivBase64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.ciphertextBase64, Base64.NO_WRAP)
        val key = deriveKey(passphrase, salt, envelope.iterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(ciphertext)
        String(plainBytes, Charsets.UTF_8)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(derived, "AES")
    }
}
