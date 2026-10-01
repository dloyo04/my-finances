package com.myfinances.reporting.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.exchange.domain.CrossRate
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.money.CurrencyCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class GetOfficialCrossRateUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val eur = CurrencyCode("EUR")
    private val usdt = CurrencyCode("USDT")

    /**
     * Only [getAllQuotes] is wired: the use case must read every source and pick the official
     * ones itself, because the official rate is spread across two feeds.
     */
    private class FakeQuotes(private val quotes: List<ExchangeRateQuote>) : ExchangeRateQuoteRepository {
        override suspend fun upsert(quote: ExchangeRateQuote) = error("not used in this test")
        override fun getQuotesForSource(sourceId: String): Flow<List<ExchangeRateQuote>> =
            error("not used in this test")
        override fun getAllQuotes(): Flow<List<ExchangeRateQuote>> = flowOf(quotes)
    }

    private fun quote(
        sourceId: String,
        base: CurrencyCode,
        quote: CurrencyCode,
        rate: String,
        date: LocalDate,
    ) = ExchangeRateQuote(
        id = "$sourceId-${base.value}-${quote.value}-$date",
        sourceId = sourceId,
        baseCurrency = base,
        quoteCurrency = quote,
        rate = BigDecimal.parseString(rate),
        effectiveDate = date,
    )

    private fun useCaseOver(vararg quotes: ExchangeRateQuote) =
        GetOfficialCrossRateUseCase(exchangeRateQuoteRepository = FakeQuotes(quotes.toList()))

    @Test
    fun `reads the stored official quote strong first`() = runTest {
        val day = LocalDate(2026, 7, 2)
        val useCase = useCaseOver(quote("default-bcv", usd, ves, "38.50", day))

        val found = useCase(usd, ves)

        assertNotNull(found)
        assertEquals(CrossRate(usd, ves, BigDecimal.parseString("38.50")), found.rate)
        assertEquals(day, found.effectiveDate)
    }

    @Test
    fun `flips a quote that was stored the other way round`() = runTest {
        val day = LocalDate(2026, 7, 2)
        val useCase = useCaseOver(quote("default-bcv", ves, usd, "0.025", day))

        val found = useCase(usd, ves)

        assertNotNull(found)
        assertEquals(CrossRate(usd, ves, BigDecimal.parseString("40.00")), found.rate)
    }

    @Test
    fun `finds the euro rate in the second official feed`() = runTest {
        val day = LocalDate(2026, 7, 2)
        val useCase = useCaseOver(
            quote("default-bcv", usd, ves, "38.50", day),
            quote("default-eur-bcv", eur, ves, "41.20", day),
        )

        val found = useCase(eur, ves)

        assertNotNull(found)
        assertEquals(CrossRate(eur, ves, BigDecimal.parseString("41.20")), found.rate)
    }

    @Test
    fun `has no rate for a pair only the street market publishes`() = runTest {
        val day = LocalDate(2026, 7, 2)
        val useCase = useCaseOver(
            quote("default-bcv", usd, ves, "38.50", day),
            quote("default-paralelo", usd, ves, "52.00", day),
            quote("default-binance-usdt", usd, ves, "53.00", day),
        )

        assertNull(useCase(usdt, ves))
    }

    @Test
    fun `ignores a parallel quote even when it is the newest for the pair`() = runTest {
        val useCase = useCaseOver(
            quote("default-bcv", usd, ves, "38.50", LocalDate(2026, 7, 1)),
            quote("default-paralelo", usd, ves, "52.00", LocalDate(2026, 7, 5)),
        )

        val found = useCase(usd, ves)

        assertNotNull(found)
        assertEquals(CrossRate(usd, ves, BigDecimal.parseString("38.50")), found.rate)
        assertEquals(LocalDate(2026, 7, 1), found.effectiveDate)
    }

    @Test
    fun `has no rate when nothing was ever stored`() = runTest {
        assertNull(useCaseOver()(usd, ves))
    }
}
