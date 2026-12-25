package com.nomoney.security.android

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Manages the hardware-backed Android Keystore KEK (`nomoney_master_kek`) and
 * wraps/unwraps the 256-bit random Database Encryption Key (DEK) so that:
 * 1. The raw DB key never sits in plaintext on disk.
 * 2. Changing the user's app-lock PIN never requires re-encrypting the 8 SQLite DBs.
 */
class KeystoreCrypto(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encryptBlob(plaintext: ByteArray): Pair<String, String> {
        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        return Base64.encodeToString(iv, Base64.NO_WRAP) to
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    fun decryptBlob(ivBase64: String, ciphertextBase64: String): ByteArray {
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    /**
     * Returns the persistent 32-byte (256-bit) Database Encryption Key (DEK),
     * generating and Keystore-wrapping it on first run.
     */
    @Synchronized
    fun getOrCreateDatabaseKey(): ByteArray {
        val wrapped = prefs.getString(KEY_WRAPPED_DEK, null)
        val iv = prefs.getString(KEY_WRAPPED_DEK_IV, null)
        if (wrapped != null && iv != null) {
            return decryptBlob(iv, wrapped)
        }
        val dek = ByteArray(32).also { secureRandom.nextBytes(it) }
        val (newIv, newWrapped) = encryptBlob(dek)
        prefs.edit()
            .putString(KEY_WRAPPED_DEK_IV, newIv)
            .putString(KEY_WRAPPED_DEK, newWrapped)
            .apply()
        return dek
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "nomoney_master_kek"
        private const val AES_GCM_NO_PADDING = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "nomoney_security_keystore"
        private const val KEY_WRAPPED_DEK = "wrapped_db_dek"
        private const val KEY_WRAPPED_DEK_IV = "wrapped_db_dek_iv"
    }
}
