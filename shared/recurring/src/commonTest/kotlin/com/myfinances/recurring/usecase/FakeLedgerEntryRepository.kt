package com.myfinances.recurring.usecase

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.Clock

/**
 * In-memory fake of `ledger`'s [LedgerEntryRepository] so recurring's use-case tests can
 * wire the REAL `CreateTransactionUseCase` (per the integration requirement) without any
 * Room/Android dependency. A hand-written fake, not a mocking framework, per project
 * test conventions.
 */
class FakeLedgerEntryRepository(
    initialEntries: List<LedgerEntry> = emptyList(),
) : LedgerEntryRepository {

    val savedEntries = linkedMapOf<String, LedgerEntry>().apply {
        initialEntries.forEach { put(it.id, it) }
    }

    override suspend fun saveEntry(entry: LedgerEntry) {
        savedEntries[entry.id] = entry
    }

    override suspend fun update(entry: LedgerEntry) {
        savedEntries[entry.id] = entry
    }

    override suspend fun softDelete(id: String) {
        val existing = savedEntries[id] ?: return
        savedEntries[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override suspend fun getById(id: String): LedgerEntry? = savedEntries[id]

    override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> =
        flowOf(savedEntries.values.filter { entry -> entry.postings.any { it.accountId == accountId } })

    override fun getAll(): Flow<List<LedgerEntry>> = flowOf(savedEntries.values.toList())
}
