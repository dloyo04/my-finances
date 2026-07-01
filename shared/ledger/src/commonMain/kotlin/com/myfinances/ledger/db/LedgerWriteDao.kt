package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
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
 *
 * [updateEntryWithPostings] replaces the full posting set: it clears every existing
 * posting for the entry before inserting the new ones, so editing an entry (which can
 * change amounts, accounts, or the number of postings) never collides with the previous
 * posting rows on their primary key.
 *
 * This is a deliberate exception to the project's general soft-delete convention, which
 * applies to entities *referenced by* a [LedgerEntry]/[PostingEntity] (accounts,
 * categories, income sources) so that history stays resolvable after they are archived.
 * A [PostingEntity] itself carries no independent identity or `archivedAt` column — it is
 * a value row owned by its parent entry, and [updateEntryRow] already overwrites that
 * parent entry's own fields in place. Replacing its postings on edit is consistent with
 * that same "current state of this entry" semantics, not a departure from it. Superseded
 * amounts are not required to remain queryable; reconciliation history is tracked instead
 * through dedicated adjustment entries (see `ReconciliationService`).
 */
@Dao
abstract class LedgerWriteDao {

    @Insert
    abstract suspend fun insertEntry(entry: LedgerEntryEntity)

    @Update
    abstract suspend fun updateEntryRow(entry: LedgerEntryEntity)

    @Insert
    abstract suspend fun insertPostings(postings: List<PostingEntity>)

    @Query("DELETE FROM postings WHERE ledger_entry_id = :ledgerEntryId")
    abstract suspend fun deletePostingsForEntry(ledgerEntryId: String)

    @Transaction
    open suspend fun saveEntryWithPostings(entry: LedgerEntryEntity, postings: List<PostingEntity>) {
        insertEntry(entry)
        insertPostings(postings)
    }

    @Transaction
    open suspend fun updateEntryWithPostings(entry: LedgerEntryEntity, postings: List<PostingEntity>) {
        updateEntryRow(entry)
        deletePostingsForEntry(entry.id)
        insertPostings(postings)
    }
}
