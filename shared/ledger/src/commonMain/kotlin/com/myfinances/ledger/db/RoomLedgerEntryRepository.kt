package com.myfinances.ledger.db

import com.myfinances.ledger.diagnostics.DataCorruptionReporter
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Room-backed adapter for [LedgerEntryRepository].
 *
 * [saveEntry] and [update] delegate to [LedgerWriteDao], which wraps the entry row, all
 * of its posting rows, and all of its category allocation rows in a single
 * `@Transaction`: for a transfer (two postings) either both postings and the entry are
 * persisted, or none of them are; for a split entry, either every allocation lands or
 * none does — Room rolls back the whole transaction if any single insert fails.
 *
 * A [com.myfinances.ledger.domain.CategoryAllocation] carries no persistence identity of
 * its own, so [allocationIdFactory] mints one row id per allocation at write time (mirrors
 * how [com.myfinances.ledger.domain.Posting.id] is already caller-supplied upstream, just
 * generated here instead since allocations don't expose an id in the domain shape).
 *
 * [softDelete] never removes rows; it sets `archivedAt` so postings and allocations
 * remain intact for balance and reporting history.
 */
class RoomLedgerEntryRepository(
    private val ledgerEntryDao: LedgerEntryDao,
    private val postingDao: PostingDao,
    private val ledgerWriteDao: LedgerWriteDao,
    private val categoryAllocationDao: CategoryAllocationDao,
    private val corruptionReporter: DataCorruptionReporter,
    private val allocationIdFactory: () -> String = { uuidString() },
) : LedgerEntryRepository {

    override suspend fun saveEntry(entry: LedgerEntry) {
        ledgerWriteDao.saveEntryWithPostings(
            entry.toEntity(),
            entry.postings.map { it.toEntity() },
            entry.categoryAllocations.map { it.toEntity(id = allocationIdFactory(), ledgerEntryId = entry.id) },
        )
    }

    override suspend fun update(entry: LedgerEntry) {
        ledgerWriteDao.updateEntryWithPostings(
            entry.toEntity(),
            entry.postings.map { it.toEntity() },
            entry.categoryAllocations.map { it.toEntity(id = allocationIdFactory(), ledgerEntryId = entry.id) },
        )
    }

    override suspend fun softDelete(id: String) {
        val existing = ledgerEntryDao.getById(id) ?: return
        ledgerEntryDao.update(existing.copy(archivedAt = Clock.System.now().toEpochMilliseconds()))
    }

    override suspend fun getById(id: String): LedgerEntry? {
        val entryEntity = ledgerEntryDao.getById(id) ?: return null
        val postings = postingDao.getByEntry(id).map { it.toDomain() }
        val allocations = categoryAllocationDao.getByEntry(id).map { it.toDomain() }
        return entryEntity.toDomain(postings, allocations)
    }

    // getByAccount/getAll use the lenient toDomainOrRecover instead of the strict toDomain:
    // a single row with corrupt debt_* columns must not fail the whole Flow<List<LedgerEntry>>
    // and take down the dashboard, entry list, and every report that observes it. The
    // corrupted row is still returned (debtInfo = null) and reported through
    // corruptionReporter, which is the only trace left that the row was damaged.
    override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> =
        ledgerEntryDao.getByAccountWithPostings(accountId).map { relations ->
            relations.map { relation ->
                relation.entry.toDomainOrRecover(
                    relation.postings.map { it.toDomain() },
                    relation.categoryAllocations.map { it.toDomain() },
                    onCorruptDebtInfo = corruptionReporter::report,
                )
            }
        }

    override fun getAll(): Flow<List<LedgerEntry>> =
        ledgerEntryDao.getAllWithPostings().map { relations ->
            relations.map { relation ->
                relation.entry.toDomainOrRecover(
                    relation.postings.map { it.toDomain() },
                    relation.categoryAllocations.map { it.toDomain() },
                    onCorruptDebtInfo = corruptionReporter::report,
                )
            }
        }

    override suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean =
        ledgerEntryDao.hasActiveEntriesForIncomeSource(incomeSourceId)
}

@OptIn(ExperimentalUuidApi::class)
private fun uuidString(): String = Uuid.random().toString()
