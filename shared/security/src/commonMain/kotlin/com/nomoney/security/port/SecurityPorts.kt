package com.nomoney.security.port

import com.nomoney.security.domain.SecuritySettings
import kotlinx.coroutines.flow.StateFlow

/**
 * Persists user security settings and salted PBKDF2 PIN hashes.
 */
interface SecurityStoragePort {
    val settings: StateFlow<SecuritySettings>

    fun setLockEnabled(enabled: Boolean)
    fun setBiometricEnabled(enabled: Boolean)
    fun setHideInRecents(enabled: Boolean)
    fun setAutoLockTimeoutSeconds(seconds: Int)

    fun setPin(pin: String)
    fun verifyPin(pin: String): Boolean
    fun clearPin()
}

/**
 * Password-based AES-256-GCM encryption/decryption for portable JSON backups.
 */
interface BackupCryptoPort {
    fun isEncrypted(payload: String): Boolean
    fun encrypt(plainJson: String, passphrase: String): String
    fun decrypt(payload: String, passphrase: String): Result<String>
}
