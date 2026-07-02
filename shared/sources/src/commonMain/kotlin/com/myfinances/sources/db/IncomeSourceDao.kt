package com.myfinances.sources.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [IncomeSourceEntity].
 *
 * [getAll] and [getActive] return a [Flow] so income-source-list screens update reactively;
 * callers that only need a one-shot snapshot collect the current value with `.first()`.
 */
@Dao
interface IncomeSourceDao {

    @Insert
    suspend fun insert(source: IncomeSourceEntity)

    @Update
    suspend fun update(source: IncomeSourceEntity)

    @Query("SELECT * FROM income_sources WHERE id = :id")
    suspend fun getById(id: String): IncomeSourceEntity?

    @Query("SELECT * FROM income_sources")
    fun getAll(): Flow<List<IncomeSourceEntity>>

    @Query("SELECT * FROM income_sources WHERE archived_at IS NULL")
    fun getActive(): Flow<List<IncomeSourceEntity>>
}
