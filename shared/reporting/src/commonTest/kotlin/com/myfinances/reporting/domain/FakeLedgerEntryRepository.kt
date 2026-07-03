package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.Clock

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

    override suspend fun update(entry: LedgerEntry) {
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
}
