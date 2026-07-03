package com.myfinances.exchange.usecase

import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * In-memory fake of [ExchangeRateQuoteRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 *
 * [upsert] mirrors the Room adapter's overwrite semantics: a quote with the same
 * (sourceId, baseCurrency, quoteCurrency, effectiveDate) key replaces the prior entry.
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
