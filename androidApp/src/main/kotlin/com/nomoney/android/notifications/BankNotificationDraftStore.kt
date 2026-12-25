package com.nomoney.android.notifications

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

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

    private val storage = DraftStorage(context)
    private val _drafts = MutableStateFlow<List<PendingBankDraft>>(emptyList())
    val drafts: StateFlow<List<PendingBankDraft>> = _drafts.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == DraftStorage.KEY || key == null) {
            synchronized(LOCK) { _drafts.value = storage.read()?.drafts.orEmpty() }
        }
    }

    init {
        synchronized(LOCK) {
            storage.preferences.registerOnSharedPreferenceChangeListener(listener)
            _drafts.value = storage.read()?.drafts.orEmpty()
        }
    }

    fun addDraft(draft: PendingBankDraft): Boolean = synchronized(LOCK) {
        val snapshot = storage.read() ?: return@synchronized false
        val current = snapshot.drafts
        if (draft.source == "STATEMENT" && draft.id in snapshot.dismissed) return@synchronized false
        val isDuplicate = current.any { existing ->
            existing.id == draft.id || (draft.source == null && existing.source == null &&
                existing.bankName == draft.bankName && existing.amount == draft.amount &&
                existing.currency == draft.currency && existing.mode == draft.mode &&
                kotlin.math.abs(existing.receivedAtEpochMs - draft.receivedAtEpochMs) < DEDUP_WINDOW_MS)
        }
        if (isDuplicate) return@synchronized false
        val (imported, bank) = current.partition { it.source != null }
        val updated = if (draft.source == null) imported + (listOf(draft) + bank).take(MAX_PENDING_DRAFTS)
            else if (imported.size >= MAX_REVIEW_DRAFTS) return@synchronized false
            else listOf(draft) + imported + bank
        persist(snapshot.copy(drafts = updated))
    }

    /** Stages the whole validated preview or refuses it; never truncates a statement. */
    fun addStatementDrafts(drafts: List<PendingBankDraft>): Boolean = synchronized(LOCK) {
        require(drafts.all { it.source == "STATEMENT" && !it.profileId.isNullOrBlank() && !it.reviewAccountId.isNullOrBlank() })
        val snapshot = storage.read() ?: return@synchronized false
        val current = snapshot.drafts
        val ids = current.mapTo(mutableSetOf()) { it.id }
        val additions = drafts.filter { it.id !in snapshot.dismissed && ids.add(it.id) }
        if (additions.isEmpty()) return@synchronized true
        if (current.count { it.source != null } + additions.size > MAX_REVIEW_DRAFTS) return@synchronized false
        persist(snapshot.copy(drafts = additions + current))
    }

    fun removeDraft(id: String): Boolean = synchronized(LOCK) {
        val snapshot = storage.read() ?: return@synchronized false
        val removed = snapshot.drafts.firstOrNull { it.id == id } ?: return@synchronized true
        // IDs are scoped to profile and account. Do not retain the dismissed row contents.
        val dismissed = if (removed.source == "STATEMENT") snapshot.dismissed + id else snapshot.dismissed
        persist(DraftSnapshot(snapshot.drafts.filterNot { it.id == id }, dismissed))
    }

    fun clearAll() {
        synchronized(LOCK) {
            if (storage.read() != null) persist(DraftSnapshot(emptyList()))
        }
    }

    private fun persist(snapshot: DraftSnapshot): Boolean {
        if (!storage.write(snapshot)) return false
        _drafts.value = snapshot.drafts
        return true
    }

    companion object {
        private val LOCK = Any()
        private const val MAX_REVIEW_DRAFTS = 500
        private const val MAX_PENDING_DRAFTS = 12
        private const val DEDUP_WINDOW_MS = 120_000L

        fun hasPendingDrafts(context: Context): Boolean = synchronized(LOCK) {
            !DraftStorage(context).read()?.drafts.isNullOrEmpty()
        }
    }
}
