package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Transaction
import androidx.room.Update

/**
 * Room data access object providing atomic cross-table writes for a [LedgerEntryEntity]
 * together with its [PostingEntity] rows.
 *
 * A ledger entry and its postings must always be persisted as a single unit: for a
 * transfer (two postings) either the entry and both postings are written, or none of
 * them are. Both [saveEntryWithPostings] and [updateEntryWithPostings] are wrapped in a
 * single `@Transaction`, so a failure on any one insert rolls back the whole write.
 */
@Dao
abstract class LedgerWriteDao {

    @Insert
    abstract suspend fun insertEntry(entry: LedgerEntryEntity)

    @Update
    abstract suspend fun updateEntryRow(entry: LedgerEntryEntity)

    @Insert
    abstract suspend fun insertPostings(postings: List<PostingEntity>)

    @Transaction
    open suspend fun saveEntryWithPostings(entry: LedgerEntryEntity, postings: List<PostingEntity>) {
        insertEntry(entry)
        insertPostings(postings)
    }

    @Transaction
    open suspend fun updateEntryWithPostings(entry: LedgerEntryEntity, postings: List<PostingEntity>) {
        updateEntryRow(entry)
        insertPostings(postings)
    }
}
