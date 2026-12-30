package com.nomoney.android.mcp

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.FileNotFoundException
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** App-private encrypted file; excluded from Android backup and independent of Room/ledger exports. */
internal class McpSitesCredentialStore(context: Context) {
    private val file = AtomicFile(File(context.applicationContext.noBackupFilesDir, FILE_NAME))
    private val vault = McpSitesCredentialVault(
        object : McpSitesEncryptedFile {
            override fun read(): ByteArray? = try {
                file.openRead().use { input ->
                    val bounded = ByteArray(McpSitesCredentialCipher.MAX_FILE_BYTES + 1)
                    var length = 0
                    while (length < bounded.size) {
                        val count = input.read(bounded, length, bounded.size - length)
                        if (count < 0) break
                        length += count
                    }
                    bounded.copyOf(length)
                }
            } catch (_: FileNotFoundException) {
                null
            }

            override fun write(bytes: ByteArray) {
                val output = file.startWrite()
                try {
                    output.write(bytes)
                    file.finishWrite(output)
                } catch (failure: Exception) {
                    file.failWrite(output)
                    throw failure
                }
            }

            override fun erase() = file.delete()
        },
        object : McpSitesKeyAccess {
            override fun existing(): SecretKey? = keyStore().getKey(KEY_ALIAS, null) as? SecretKey

            override fun create(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
                init(
                    KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .setRandomizedEncryptionRequired(true)
                        .build(),
                )
                generateKey()
            }

            override fun erase() {
                val keyStore = keyStore()
                if (keyStore.containsAlias(KEY_ALIAS)) keyStore.deleteEntry(KEY_ALIAS)
            }
        },
    )

    fun load(): McpSitesCredentials? = synchronized(lock) { vault.load() }
    fun save(credentials: McpSitesCredentials) = synchronized(lock) { vault.save(credentials) }

    /** Called only after explicit confirmation and after stopping the remote session. */
    fun forget() = synchronized(lock) { vault.forget() }

    private fun keyStore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }

    private companion object {
        val lock = Any()
        const val KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "nomoney.sites.credentials.v1"
        const val FILE_NAME = "nomoney-sites-credentials.v1.enc"
    }
}
