package com.myfinances.exchange.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [ExchangeRateQuoteEntity].
 *
 * [upsert] relies on the unique index over (source_id, base_currency, quote_currency,
 * effective_date) declared on [ExchangeRateQuoteEntity]: inserting a quote that collides
 * with an existing one on that key replaces the old row (deletes it and inserts the new
 * one) instead of throwing a constraint violation or silently duplicating the row — this
 * is how same-day re-entry for the same source+pair+date "overwrites" per the domain spec.
 */
@Dao
interface ExchangeRateQuoteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(quote: ExchangeRateQuoteEntity)

    @Query("SELECT * FROM exchange_rate_quotes WHERE source_id = :sourceId")
    fun getQuotesForSource(sourceId: String): Flow<List<ExchangeRateQuoteEntity>>

    @Query("SELECT * FROM exchange_rate_quotes")
    fun getAllQuotes(): Flow<List<ExchangeRateQuoteEntity>>
}
