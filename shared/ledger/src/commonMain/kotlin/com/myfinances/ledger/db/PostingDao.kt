package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/**
 * Room data access object for [PostingEntity].
 */
@Dao
interface PostingDao {

    @Insert
    suspend fun insert(posting: PostingEntity)

    @Query("SELECT * FROM postings WHERE ledger_entry_id = :ledgerEntryId")
    suspend fun getByEntry(ledgerEntryId: String): List<PostingEntity>

    @Query("SELECT * FROM postings WHERE account_id = :accountId")
    suspend fun getByAccount(accountId: String): List<PostingEntity>
}
