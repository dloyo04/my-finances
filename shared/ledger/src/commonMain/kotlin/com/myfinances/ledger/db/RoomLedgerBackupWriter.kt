package com.myfinances.ledger.db

import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerBackupWriter
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Room-backed adapter for [LedgerBackupWriter].
 *
 * [replaceAll] delegates to [LedgerWriteDao.replaceAll], which wipes every existing
 * account and ledger entry and inserts the given ones in a single `@Transaction` —
 * postings and category allocations are reaped from the old entries via their FK
 * `ON DELETE CASCADE`, and inserted fresh for the new entries.
 *
 * A [com.myfinances.ledger.domain.CategoryAllocation] carries no persistence identity of
 * its own (mirrors [RoomLedgerEntryRepository]), so [allocationIdFactory] mints one row id
 * per allocation at write time — this does not violate id preservation, since a category
 * allocation has no id in the backup document to preserve in the first place.
 */
class RoomLedgerBackupWriter(
    private val ledgerWriteDao: LedgerWriteDao,
    private val allocationIdFactory: () -> String = { uuidString() },
) : LedgerBackupWriter {

    override suspend fun replaceAll(accounts: List<Account>, entries: List<LedgerEntry>) {
        ledgerWriteDao.replaceAll(
            accounts = accounts.map { it.toEntity() },
            entries = entries.map { it.toEntity() },
            postings = entries.flatMap { entry -> entry.postings.map { it.toEntity() } },
            categoryAllocations = entries.flatMap { entry ->
                entry.categoryAllocations.map { it.toEntity(id = allocationIdFactory(), ledgerEntryId = entry.id) }
            },
        )
    }
}

@OptIn(ExperimentalUuidApi::class)
private fun uuidString(): String = Uuid.random().toString()
