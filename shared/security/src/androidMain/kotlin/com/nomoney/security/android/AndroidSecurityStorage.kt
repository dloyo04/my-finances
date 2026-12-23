package com.nomoney.security.android

import android.content.Context
import android.util.Base64
import com.nomoney.security.domain.SecuritySettings
import com.nomoney.security.port.SecurityStoragePort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Android persistence for [SecuritySettings] and Keystore-wrapped PBKDF2 PIN hashes.
 */
class AndroidSecurityStorage(
    context: Context,
    private val keystoreCrypto: KeystoreCrypto,
) : SecurityStoragePort {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    private val _settings = MutableStateFlow(readSettings())
    override val settings: StateFlow<SecuritySettings> = _settings.asStateFlow()

    override fun setLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply()
        _settings.value = readSettings()
    }

    override fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        _settings.value = readSettings()
    }

    override fun setHideInRecents(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_IN_RECENTS, enabled).apply()
        _settings.value = readSettings()
    }

    override fun setAutoLockTimeoutSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_AUTO_LOCK_SECONDS, seconds.coerceAtLeast(0)).apply()
        _settings.value = readSettings()
    }

    override fun setPin(pin: String) {
        require(pin.length in 4..8 && pin.all { it.isDigit() }) {
            "El PIN debe tener entre 4 y 8 dígitos."
        }
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val hash = pbkdf2(pin, salt)
        val combined = salt + hash
        val (iv, blob) = keystoreCrypto.encryptBlob(combined)
        prefs.edit()
            .putString(KEY_PIN_IV, iv)
            .putString(KEY_PIN_BLOB, blob)
            .apply()
        _settings.value = readSettings()
    }

    override fun verifyPin(pin: String): Boolean {
        val iv = prefs.getString(KEY_PIN_IV, null) ?: return false
        val blob = prefs.getString(KEY_PIN_BLOB, null) ?: return false
        return runCatching {
            val combined = keystoreCrypto.decryptBlob(iv, blob)
            if (combined.size != 48) return false
            val salt = combined.copyOfRange(0, 16)
            val expectedHash = combined.copyOfRange(16, 48)
            val actualHash = pbkdf2(pin, salt)
            MessageDigest.isEqual(expectedHash, actualHash)
        }.getOrDefault(false)
    }

    override fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_IV)
            .remove(KEY_PIN_BLOB)
            .putBoolean(KEY_LOCK_ENABLED, false)
            .apply()
        _settings.value = readSettings()
    }

    private fun readSettings(): SecuritySettings {
        val pinConfigured = prefs.contains(KEY_PIN_BLOB) && prefs.contains(KEY_PIN_IV)
        return SecuritySettings(
            lockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false) && pinConfigured,
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true),
            pinConfigured = pinConfigured,
            hideInRecents = prefs.getBoolean(KEY_HIDE_IN_RECENTS, false),
            autoLockTimeoutSeconds = prefs.getInt(KEY_AUTO_LOCK_SECONDS, 60),
            databaseEncrypted = true,
        )
    }

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PIN_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return derived
    }

    companion object {
        private const val PREFS_NAME = "nomoney_security_prefs"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_HIDE_IN_RECENTS = "hide_in_recents"
        private const val KEY_AUTO_LOCK_SECONDS = "auto_lock_seconds"
        private const val KEY_PIN_IV = "pin_iv"
        private const val KEY_PIN_BLOB = "pin_blob"
        private const val PIN_ITERATIONS = 120_000
    }
}
