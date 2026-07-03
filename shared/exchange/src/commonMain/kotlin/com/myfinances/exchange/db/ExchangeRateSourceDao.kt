package com.myfinances.exchange.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [ExchangeRateSourceEntity].
 *
 * [getAll] and [getActive] return a [Flow] so source-list screens update reactively;
 * callers that only need a one-shot snapshot collect the current value with `.first()`.
 */
@Dao
interface ExchangeRateSourceDao {

    @Insert
    suspend fun insert(source: ExchangeRateSourceEntity)

    /** Room runs a multi-row insert inside a single transaction, so seeding is atomic. */
    @Insert
    suspend fun insertAll(sources: List<ExchangeRateSourceEntity>)

    @Update
    suspend fun update(source: ExchangeRateSourceEntity)

    @Query("SELECT * FROM exchange_rate_sources WHERE id = :id")
    suspend fun getById(id: String): ExchangeRateSourceEntity?

    @Query("SELECT * FROM exchange_rate_sources")
    fun getAll(): Flow<List<ExchangeRateSourceEntity>>

    @Query("SELECT * FROM exchange_rate_sources WHERE archived_at IS NULL")
    fun getActive(): Flow<List<ExchangeRateSourceEntity>>
}
