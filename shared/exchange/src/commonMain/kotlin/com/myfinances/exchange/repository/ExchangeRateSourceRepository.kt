package com.myfinances.exchange.repository

import com.myfinances.exchange.domain.ExchangeRateSource
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [ExchangeRateSource] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomExchangeRateSourceRepository`) implements it in the data layer.
 */
interface ExchangeRateSourceRepository {

    /** Persists a new exchange rate source. */
    suspend fun create(source: ExchangeRateSource)

    /**
     * Persists multiple exchange rate sources atomically — all rows are inserted or none
     * are. Used by [com.myfinances.exchange.domain.ExchangeRateSourceSeeder] so a process
     * death mid-seed can never leave a partial default set behind.
     */
    suspend fun createAll(sources: List<ExchangeRateSource>)

    /** Persists changes to an existing exchange rate source (rename, restyle the note). */
    suspend fun update(source: ExchangeRateSource)

    /** Marks the exchange rate source identified by [id] as archived (soft delete). */
    suspend fun archive(id: String)

    /** Returns the exchange rate source identified by [id], or null if none exists. */
    suspend fun getById(id: String): ExchangeRateSource?

    /** Reactive stream of every exchange rate source that has not been archived. */
    fun getActive(): Flow<List<ExchangeRateSource>>

    /** Reactive stream of every exchange rate source, including archived ones. */
    fun getAll(): Flow<List<ExchangeRateSource>>
}
