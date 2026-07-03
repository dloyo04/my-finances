package com.myfinances.reporting.domain

import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * In-memory fake of [ExchangeRateQuoteRepository] for reporting-service unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions — mirrors
 * `:shared:exchange`'s own `FakeExchangeRateQuoteRepository` precedent.
 */
class FakeExchangeRateQuoteRepository(
    initialQuotes: List<ExchangeRateQuote> = emptyList(),
) : ExchangeRateQuoteRepository {

    private val quotes = linkedMapOf<String, ExchangeRateQuote>().apply {
        initialQuotes.forEach { put(it.key(), it) }
    }

    override suspend fun upsert(quote: ExchangeRateQuote) {
        quotes[quote.key()] = quote
    }

    override fun getQuotesForSource(sourceId: String): Flow<List<ExchangeRateQuote>> =
        flowOf(quotes.values.filter { it.sourceId == sourceId })

    override fun getAllQuotes(): Flow<List<ExchangeRateQuote>> = flowOf(quotes.values.toList())

    private fun ExchangeRateQuote.key() = "$sourceId|${baseCurrency.value}|${quoteCurrency.value}|$effectiveDate"
}
