package com.nomoney.android.notifications

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PendingBankDraft(
    val id: String,
    val bankName: String,
    val mode: String,
    val amount: String,
    val currency: String,
    val note: String? = null,
    val receivedAtEpochMs: Long,
)

/**
 * Local offline store for suggested transaction drafts detected from bank notifications
 * (BDV, Mercantil, Tesoro, Bancamiga, BVC, Binance). Deduplicates identical alerts within
 * a 2-minute window and exposes live updates as a [StateFlow].
 */
class BankNotificationDraftStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _drafts = MutableStateFlow(readDrafts())
    val drafts: StateFlow<List<PendingBankDraft>> = _drafts.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_DRAFTS) {
            _drafts.value = readDrafts()
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    @Synchronized
    fun addDraft(draft: PendingBankDraft): Boolean {
        val current = readDrafts()
        val isDuplicate = current.any { existing ->
            existing.bankName == draft.bankName &&
                existing.amount == draft.amount &&
                existing.currency == draft.currency &&
                existing.mode == draft.mode &&
                kotlin.math.abs(existing.receivedAtEpochMs - draft.receivedAtEpochMs) < DEDUP_WINDOW_MS
        }
        if (isDuplicate) return false

        val updated = (listOf(draft) + current).take(MAX_PENDING_DRAFTS)
        writeDrafts(updated)
        return true
    }

    @Synchronized
    fun removeDraft(id: String) {
        val updated = readDrafts().filterNot { it.id == id }
        writeDrafts(updated)
    }

    @Synchronized
    fun clearAll() {
        writeDrafts(emptyList())
    }

    private fun readDrafts(): List<PendingBankDraft> = readDrafts(prefs)

    private fun writeDrafts(list: List<PendingBankDraft>) {
        val raw = runCatching { json.encodeToString(list) }.getOrDefault("[]")
        prefs.edit().putString(KEY_DRAFTS, raw).apply()
        _drafts.value = list
    }

    companion object {
        private const val PREFS_NAME = "nomoney_bank_drafts_prefs"
        private const val KEY_DRAFTS = "pending_bank_drafts_json"
        private const val MAX_PENDING_DRAFTS = 12
        private const val DEDUP_WINDOW_MS = 120_000L
        private val json = Json { ignoreUnknownKeys = true }

        /** Reading the actual pending drafts does not register another preferences listener. */
        fun hasPendingDrafts(context: Context): Boolean = readDrafts(
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
        ).isNotEmpty()

        private fun readDrafts(prefs: SharedPreferences): List<PendingBankDraft> {
            val raw = prefs.getString(KEY_DRAFTS, null) ?: return emptyList()
            return runCatching { json.decodeFromString<List<PendingBankDraft>>(raw) }.getOrDefault(emptyList())
        }
    }
}
