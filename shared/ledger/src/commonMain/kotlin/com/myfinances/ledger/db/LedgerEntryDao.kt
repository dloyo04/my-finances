package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [LedgerEntryEntity].
 *
 * [getByAccount] joins against [PostingEntity] because the account each entry affects
 * is recorded on its postings, not on the entry itself (an entry can touch two accounts
 * for a transfer).
 */
@Dao
interface LedgerEntryDao {

    @Insert
    suspend fun insert(entry: LedgerEntryEntity)

    @Update
    suspend fun update(entry: LedgerEntryEntity)

    @Query("SELECT * FROM ledger_entries WHERE id = :id")
    suspend fun getById(id: String): LedgerEntryEntity?

    @Query("SELECT * FROM ledger_entries ORDER BY occurred_at DESC")
    fun getAll(): Flow<List<LedgerEntryEntity>>

    @Query(
        """
        SELECT DISTINCT le.* FROM ledger_entries le
        INNER JOIN postings p ON p.ledger_entry_id = le.id
        WHERE p.account_id = :accountId
        ORDER BY le.occurred_at DESC
        """
    )
    fun getByAccount(accountId: String): Flow<List<LedgerEntryEntity>>

    // --- Batch-loading queries (entry + postings in 2 queries, not N+1) ---

    @Transaction
    @Query("SELECT * FROM ledger_entries ORDER BY occurred_at DESC")
    fun getAllWithPostings(): Flow<List<LedgerEntryWithPostings>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT le.* FROM ledger_entries le
        INNER JOIN postings p ON p.ledger_entry_id = le.id
        WHERE p.account_id = :accountId
        ORDER BY le.occurred_at DESC
        """
    )
    fun getByAccountWithPostings(accountId: String): Flow<List<LedgerEntryWithPostings>>

    // Indexed existence probe against the income_source_id index already declared on this
    // table — a soft-deleted entry (archived_at IS NOT NULL) never counts.
    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM ledger_entries
            WHERE income_source_id = :incomeSourceId AND archived_at IS NULL
        )
        """
    )
    suspend fun hasActiveEntriesForIncomeSource(incomeSourceId: String): Boolean
}
