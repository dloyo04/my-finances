package com.myfinances.exchange.repository

import com.myfinances.exchange.domain.ExchangeRateQuote
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [ExchangeRateQuote] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomExchangeRateQuoteRepository`) implements it in the data layer.
 */
interface ExchangeRateQuoteRepository {

    /**
     * Persists [quote], overwriting any existing quote for the same
     * (sourceId, baseCurrency, quoteCurrency, effectiveDate) key — same-day re-entry for
     * that key always wins over whatever was recorded before.
     */
    suspend fun upsert(quote: ExchangeRateQuote)

    /** Reactive stream of every quote recorded for [sourceId]. */
    fun getQuotesForSource(sourceId: String): Flow<List<ExchangeRateQuote>>

    /**
     * Reactive stream of every quote across all sources. Feeds
     * [com.myfinances.exchange.domain.ExchangeRateService], which is pure and takes a
     * `List<ExchangeRateQuote>` parameter rather than performing I/O itself.
     */
    fun getAllQuotes(): Flow<List<ExchangeRateQuote>>
}
