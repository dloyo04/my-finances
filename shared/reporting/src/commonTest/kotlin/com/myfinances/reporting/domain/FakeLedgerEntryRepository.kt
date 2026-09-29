package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlin.time.Clock

/** In-memory fake of [LedgerEntryRepository] for reporting-service unit tests. */
class FakeLedgerEntryRepository(
    initialEntries: List<LedgerEntry> = emptyList(),
) : LedgerEntryRepository {

    private val entries = linkedMapOf<String, LedgerEntry>().apply {
        initialEntries.forEach { put(it.id, it) }
    }

    override suspend fun saveEntry(entry: LedgerEntry) {
        entries[entry.id] = entry
    }

    // Mirrors RoomLedgerEntryRepository: update replaces a *stored* entry. An unknown id
    // matches no row and its postings then violate the ledger_entry_id foreign key, so the
    // real write throws and stores nothing. Pinned by RoomLedgerEntryRepositoryTest.
    override suspend fun update(entry: LedgerEntry) {
        check(entries.containsKey(entry.id)) { "cannot update unknown entry ${entry.id}" }
        entries[entry.id] = entry
    }

    override suspend fun softDelete(id: String) {
        val existing = entries[id] ?: return
        entries[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override suspend fun getById(id: String): LedgerEntry? = entries[id]

    override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> =
        flowOf(entries.values.filter { entry -> entry.postings.any { it.accountId == accountId } })

    override fun getAll(): Flow<List<LedgerEntry>> = flowOf(entries.values.toList())

    override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean =
        entries.values.any { it.incomeSourceId == incomeSourceId && it.archivedAt == null }
}
