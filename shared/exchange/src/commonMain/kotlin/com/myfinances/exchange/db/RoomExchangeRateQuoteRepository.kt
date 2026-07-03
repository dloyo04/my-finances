package com.myfinances.exchange.db

import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed adapter for [ExchangeRateQuoteRepository], delegating to [ExchangeRateQuoteDao].
 *
 * See [ExchangeRateQuoteDao.upsert] for how same-day re-entry overwrites the prior quote
 * for the same (source, base, quote, date) key.
 */
class RoomExchangeRateQuoteRepository(
    private val exchangeRateQuoteDao: ExchangeRateQuoteDao,
) : ExchangeRateQuoteRepository {

    override suspend fun upsert(quote: ExchangeRateQuote) {
        exchangeRateQuoteDao.upsert(quote.toEntity())
    }

    override fun getQuotesForSource(sourceId: String): Flow<List<ExchangeRateQuote>> =
        exchangeRateQuoteDao.getQuotesForSource(sourceId).map { quotes -> quotes.map { it.toDomain() } }

    override fun getAllQuotes(): Flow<List<ExchangeRateQuote>> =
        exchangeRateQuoteDao.getAllQuotes().map { quotes -> quotes.map { it.toDomain() } }
}
