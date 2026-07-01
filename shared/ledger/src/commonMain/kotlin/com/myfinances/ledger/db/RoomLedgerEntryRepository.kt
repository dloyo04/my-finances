package com.myfinances.ledger.db

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

/**
 * Room-backed adapter for [LedgerEntryRepository].
 *
 * [saveEntry] and [update] delegate to [LedgerWriteDao], which wraps the entry row and
 * all of its posting rows in a single `@Transaction`: for a transfer (two postings)
 * either both postings and the entry are persisted, or none of them are — Room rolls
 * back the whole transaction if any single insert fails.
 *
 * [softDelete] never removes rows; it sets `archivedAt` so postings remain intact for
 * balance history.
 */
class RoomLedgerEntryRepository(
    private val ledgerEntryDao: LedgerEntryDao,
    private val postingDao: PostingDao,
    private val ledgerWriteDao: LedgerWriteDao,
) : LedgerEntryRepository {

    override suspend fun saveEntry(entry: LedgerEntry) {
        ledgerWriteDao.saveEntryWithPostings(entry.toEntity(), entry.postings.map { it.toEntity() })
    }

    override suspend fun update(entry: LedgerEntry) {
        ledgerWriteDao.updateEntryWithPostings(entry.toEntity(), entry.postings.map { it.toEntity() })
    }

    override suspend fun softDelete(id: String) {
        val existing = ledgerEntryDao.getById(id) ?: return
        ledgerEntryDao.update(existing.copy(archivedAt = Clock.System.now().toEpochMilliseconds()))
    }

    override suspend fun getById(id: String): LedgerEntry? {
        val entryEntity = ledgerEntryDao.getById(id) ?: return null
        val postings = postingDao.getByEntry(id).map { it.toDomain() }
        return entryEntity.toDomain(postings)
    }

    override fun getByAccount(accountId: String): Flow<List<LedgerEntry>> =
        ledgerEntryDao.getByAccount(accountId).map { entries ->
            entries.map { entryEntity ->
                val postings = postingDao.getByEntry(entryEntity.id).map { it.toDomain() }
                entryEntity.toDomain(postings)
            }
        }

    override fun getAll(): Flow<List<LedgerEntry>> =
        ledgerEntryDao.getAll().map { entries ->
            entries.map { entryEntity ->
                val postings = postingDao.getByEntry(entryEntity.id).map { it.toDomain() }
                entryEntity.toDomain(postings)
            }
        }
}
