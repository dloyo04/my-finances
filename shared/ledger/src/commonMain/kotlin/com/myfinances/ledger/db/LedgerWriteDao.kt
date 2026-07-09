package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

/**
 * Room data access object providing atomic cross-table writes for a [LedgerEntryEntity]
 * together with its [PostingEntity] and [CategoryAllocationEntity] rows.
 *
 * A ledger entry, its postings, and its category allocations must always be persisted as
 * a single unit: for a transfer (two postings) either the entry and both postings are
 * written, or none of them are; for a split entry, either the entry and every allocation
 * land, or none do. Both [saveEntryWithPostings] and [updateEntryWithPostings] are wrapped
 * in a single `@Transaction`, so a failure on any one insert rolls back the whole write.
 *
 * [updateEntryWithPostings] replaces the full posting and allocation sets: it clears every
 * existing row for the entry before inserting the new ones, so editing an entry (which can
 * change amounts, accounts, split allocations, or the number of postings) never collides
 * with the previous rows on their primary key.
 *
 * This is a deliberate exception to the project's general soft-delete convention, which
 * applies to entities *referenced by* a [LedgerEntry]/[PostingEntity] (accounts,
 * categories, income sources) so that history stays resolvable after they are archived.
 * A [PostingEntity] or [CategoryAllocationEntity] itself carries no independent identity
 * or `archivedAt` column — each is a value row owned by its parent entry, and
 * [updateEntryRow] already overwrites that parent entry's own fields in place. Replacing
 * its postings/allocations on edit is consistent with that same "current state of this
 * entry" semantics, not a departure from it. Superseded amounts are not required to remain
 * queryable; reconciliation history is tracked instead through dedicated adjustment
 * entries (see `ReconciliationService`).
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

    @Insert
    abstract suspend fun insertCategoryAllocations(allocations: List<CategoryAllocationEntity>)

    @Query("DELETE FROM category_allocation WHERE ledger_entry_id = :ledgerEntryId")
    abstract suspend fun deleteCategoryAllocationsForEntry(ledgerEntryId: String)

    @Transaction
    open suspend fun saveEntryWithPostings(
        entry: LedgerEntryEntity,
        postings: List<PostingEntity>,
        categoryAllocations: List<CategoryAllocationEntity> = emptyList(),
    ) {
        insertEntry(entry)
        insertPostings(postings)
        if (categoryAllocations.isNotEmpty()) {
            insertCategoryAllocations(categoryAllocations)
        }
    }

    @Transaction
    open suspend fun updateEntryWithPostings(
        entry: LedgerEntryEntity,
        postings: List<PostingEntity>,
        categoryAllocations: List<CategoryAllocationEntity> = emptyList(),
    ) {
        updateEntryRow(entry)
        deletePostingsForEntry(entry.id)
        insertPostings(postings)
        deleteCategoryAllocationsForEntry(entry.id)
        if (categoryAllocations.isNotEmpty()) {
            insertCategoryAllocations(categoryAllocations)
        }
    }

    @Query("DELETE FROM accounts")
    abstract suspend fun deleteAllAccounts()

    @Query("DELETE FROM ledger_entries")
    abstract suspend fun deleteAllEntries()

    @Insert
    abstract suspend fun insertAccounts(accounts: List<AccountEntity>)

    @Insert
    abstract suspend fun insertEntries(entries: List<LedgerEntryEntity>)

    /**
     * Restore-only, full-replace write: wipes every existing account and ledger entry
     * (deleting `ledger_entries` cascades its `postings` and `category_allocation` rows via
     * their FK `ON DELETE CASCADE`) and inserts [accounts], [entries], [postings], and
     * [categoryAllocations] in their place, atomically. Ids are inserted verbatim — this
     * is the only writer that must preserve a backup's original ids rather than mint new
     * ones.
     *
     * This is a deliberate, narrow exception to the project's soft-delete convention for
     * accounts and ledger entries: it applies ONLY to restoring a backup, never to normal
     * user-facing deletion (accounts are still archived, never hard-deleted, everywhere
     * else). A restore replaces the entire local ledger with the backup's content in one
     * atomic transaction — there is no partial state where some history survives and some
     * doesn't, so there is nothing left dangling for `archivedAt`-based history to resolve
     * against. The backup itself is the new, complete history; anything not in it is, by
     * definition, not part of the data set being restored to.
     */
    @Transaction
    open suspend fun replaceAll(
        accounts: List<AccountEntity>,
        entries: List<LedgerEntryEntity>,
        postings: List<PostingEntity>,
        categoryAllocations: List<CategoryAllocationEntity>,
    ) {
        deleteAllEntries()
        deleteAllAccounts()
        insertAccounts(accounts)
        insertEntries(entries)
        if (postings.isNotEmpty()) {
            insertPostings(postings)
        }
        if (categoryAllocations.isNotEmpty()) {
            insertCategoryAllocations(categoryAllocations)
        }
    }
}
