package com.nomoney.security.domain

import kotlinx.serialization.Serializable

/**
 * User-configured security posture for NoMoney.
 * Pure domain value — zero framework imports.
 */
data class SecuritySettings(
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val pinConfigured: Boolean = false,
    val hideInRecents: Boolean = false,
    val autoLockTimeoutSeconds: Int = 60,
    val databaseEncrypted: Boolean = true,
)

/**
 * Self-describing AES-256-GCM encrypted backup envelope.
 * Allows backwards-compatible detection alongside plaintext v1/v2 JSON backups.
 */
@Serializable
data class EncryptedBackupEnvelope(
    val format: String = FORMAT_ID,
    val version: Int = CURRENT_VERSION,
    val kdf: String = KDF_PBKDF2_SHA256,
    val iterations: Int = DEFAULT_ITERATIONS,
    val saltBase64: String,
    val ivBase64: String,
    val ciphertextBase64: String,
) {
    companion object {
        const val FORMAT_ID = "nomoney-encrypted-backup"
        const val CURRENT_VERSION = 1
        const val KDF_PBKDF2_SHA256 = "PBKDF2-HMAC-SHA256"
        const val DEFAULT_ITERATIONS = 210_000
    }
}
