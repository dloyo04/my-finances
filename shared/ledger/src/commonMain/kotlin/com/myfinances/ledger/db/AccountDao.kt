package com.myfinances.ledger.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [AccountEntity].
 *
 * [getAll] and [getActive] return a [Flow] so account-list screens update reactively as
 * accounts are added or archived; callers that only need a one-shot snapshot collect the
 * current value with `.first()`.
 */
@Dao
interface AccountDao {

    @Insert
    suspend fun insert(account: AccountEntity)

    @Update
    suspend fun update(account: AccountEntity)

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: String): AccountEntity?

    @Query("SELECT * FROM accounts")
    fun getAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE archived_at IS NULL")
    fun getActive(): Flow<List<AccountEntity>>
}
