package com.nomoney.android.notifications

import android.content.Context
import com.nomoney.security.android.KeystoreCrypto
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class DraftSnapshot(
    val drafts: List<PendingBankDraft>,
    val dismissed: Set<String> = emptySet(),
)

internal interface DraftProtection {
    fun seal(bytes: ByteArray): String
    fun open(blob: String): ByteArray
}

private class KeystoreDraftProtection(context: Context) : DraftProtection {
    private val crypto = KeystoreCrypto(context)

    override fun seal(bytes: ByteArray): String {
        val (iv, ciphertext) = crypto.encryptBlob(bytes)
        return "$iv:$ciphertext"
    }

    override fun open(blob: String): ByteArray =
        crypto.decryptBlob(blob.substringBefore(':'), blob.substringAfter(':'))
}

/** One envelope keeps pending rows and their replay protection in the same write. */
internal class DraftStorage(context: Context) {
    private val app = context.applicationContext
    val preferences = app.getSharedPreferences("nomoney_bank_drafts_prefs", Context.MODE_PRIVATE)
    private val protection by lazy { app as? DraftProtection ?: KeystoreDraftProtection(app) }

    // A locked key or malformed payload is not an empty store. Writers must refuse the update.
    fun read(): DraftSnapshot? = try {
        val raw = preferences.getString(KEY, null)
        when {
            raw == null -> DraftSnapshot(emptyList())
            raw.startsWith(PREFIX) -> json.decodeFromString<DraftSnapshot>(
                protection.open(raw.removePrefix(PREFIX)).decodeToString(throwOnInvalidSequence = true),
            )
            else -> {
                val rows = json.decodeFromString<List<PendingBankDraft>>(raw)
                val snapshot = DraftSnapshot(rows)
                if (write(snapshot)) snapshot else null
            }
        }
    } catch (_: Exception) {
        null
    }

    fun write(snapshot: DraftSnapshot): Boolean {
        // A preferences listener may run synchronously during a legacy upgrade or rollback.
        if (writing) return false
        writing = true
        return try {
            val encoded = protection.seal(json.encodeToString(snapshot).encodeToByteArray())
            val previous = preferences.getString(KEY, null)
            val saved = preferences.edit().putString(KEY, PREFIX + encoded).commit()
            // Android updates its in-memory map before notifying the caller of a disk failure.
            if (!saved) preferences.edit().putString(KEY, previous).commit()
            saved
        } catch (_: Exception) {
            false
        } finally {
            writing = false
        }
    }

    companion object {
        // All reads and writes run under the draft store's process-wide lock.
        private var writing = false
        const val KEY = "pending_bank_drafts_json"
        private const val PREFIX = "protected-v1:"
        private val json = Json { ignoreUnknownKeys = true }
    }
}
