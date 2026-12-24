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
    val profileId: String? = null,
    val reviewDate: String? = null,
    val reviewAccountId: String? = null,
    val reviewCategoryId: String? = null,
    val source: String? = null,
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

    fun addDraft(draft: PendingBankDraft): Boolean = synchronized(LOCK) {
        val current = readDrafts()
        val isDuplicate = current.any { existing ->
            existing.id == draft.id || (draft.source == null && existing.source == null &&
                existing.bankName == draft.bankName && existing.amount == draft.amount &&
                existing.currency == draft.currency && existing.mode == draft.mode &&
                kotlin.math.abs(existing.receivedAtEpochMs - draft.receivedAtEpochMs) < DEDUP_WINDOW_MS)
        }
        if (isDuplicate) return@synchronized false
        // Imported rows and confirmed captures must not be evicted by a bank notification.
        val imported = current.filter { it.source != null }
        val bank = current.filter { it.source == null }
        val updated = if (draft.source == null) imported + (listOf(draft) + bank).take(MAX_PENDING_DRAFTS)
            else if (imported.size >= MAX_REVIEW_DRAFTS) return@synchronized false
            else listOf(draft) + imported + bank
        writeDrafts(updated)
        true
    }

    /** Stages the whole validated preview or refuses it; never truncates a statement. */
    fun addStatementDrafts(drafts: List<PendingBankDraft>): Boolean = synchronized(LOCK) {
        require(drafts.all { it.source == "STATEMENT" && it.profileId != null && it.reviewAccountId != null })
        val current = readDrafts()
        val existingIds = current.map { it.id }.toSet()
        val additions = drafts.filterNot { it.id in existingIds }.distinctBy { it.id }
        if (current.count { it.source != null } + additions.size > MAX_REVIEW_DRAFTS) return@synchronized false
        writeDrafts(additions + current)
        true
    }

    fun removeDraft(id: String) = synchronized(LOCK) {
        writeDrafts(readDrafts().filterNot { it.id == id })
    }

    fun clearAll() = synchronized(LOCK) { writeDrafts(emptyList()) }

    private fun readDrafts(): List<PendingBankDraft> = readDrafts(prefs)

    private fun writeDrafts(list: List<PendingBankDraft>) {
        val raw = json.encodeToString(list)
        prefs.edit().putString(KEY_DRAFTS, raw).apply()
        _drafts.value = list
    }

    companion object {
        private const val PREFS_NAME = "nomoney_bank_drafts_prefs"
        private const val KEY_DRAFTS = "pending_bank_drafts_json"
        private val LOCK = Any()
        private const val MAX_REVIEW_DRAFTS = 500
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
