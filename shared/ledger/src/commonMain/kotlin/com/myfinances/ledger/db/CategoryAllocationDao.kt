package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

/**
 * Room data access object for [CategoryAllocationEntity].
 */
@Dao
interface CategoryAllocationDao {

    @Insert
    suspend fun insertAll(allocations: List<CategoryAllocationEntity>)

    @Query("SELECT * FROM category_allocation WHERE ledger_entry_id = :ledgerEntryId")
    suspend fun getByEntry(ledgerEntryId: String): List<CategoryAllocationEntity>

    @Query("DELETE FROM category_allocation WHERE ledger_entry_id = :ledgerEntryId")
    suspend fun deleteByEntry(ledgerEntryId: String)
}
