package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ExchangeRateServiceLatestCrossRateTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val eur = CurrencyCode("EUR")
    private val usdt = CurrencyCode("USDT")

    private val bcv = "default-bcv"
    private val eurBcv = "default-eur-bcv"
    private val paralelo = "default-paralelo"
    private val binance = "default-binance-usdt"

    private val official = setOf(bcv, eurBcv)

    private val service = ExchangeRateService()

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

    private fun assertRate(expected: DatedCrossRate?, strong: CurrencyCode, weak: CurrencyCode, weakPerStrong: String, date: LocalDate) {
        assertNotNull(expected)
        assertEquals(CrossRate(strong, weak, BigDecimal.parseString(weakPerStrong)), expected.rate)
        assertEquals(date, expected.effectiveDate)
    }

    @Test
    fun `a directly stored quote is read strong first`() {
        val day = LocalDate(2026, 7, 2)
        val quotes = listOf(quote(bcv, usd, ves, "38.50", day))

        val found = service.latestCrossRate(quotes, official, usd, ves)

        assertRate(found, strong = usd, weak = ves, weakPerStrong = "38.50", date = day)
    }

    @Test
    fun `the order the currencies are asked in does not matter`() {
        val day = LocalDate(2026, 7, 2)
        val quotes = listOf(quote(bcv, usd, ves, "38.50", day))

        val found = service.latestCrossRate(quotes, official, ves, usd)

        assertRate(found, strong = usd, weak = ves, weakPerStrong = "38.50", date = day)
    }

    @Test
    fun `an inverted quote is shown strong first through its reciprocal`() {
        val day = LocalDate(2026, 7, 2)
        val quotes = listOf(quote(bcv, ves, usd, "0.025", day))

        val found = service.latestCrossRate(quotes, official, ves, usd)

        assertRate(found, strong = usd, weak = ves, weakPerStrong = "40.00", date = day)
    }

    @Test
    fun `the newest quote wins across both official sources`() {
        val older = LocalDate(2026, 7, 1)
        val newer = LocalDate(2026, 7, 3)
        val quotes = listOf(
            quote(bcv, eur, ves, "41.00", newer),
            quote(eurBcv, eur, ves, "40.00", older),
        )

        val found = service.latestCrossRate(quotes, official, eur, ves)

        assertRate(found, strong = eur, weak = ves, weakPerStrong = "41.00", date = newer)
    }

    @Test
    fun `the newest quote wins when it comes from the second official source`() {
        val older = LocalDate(2026, 7, 1)
        val newer = LocalDate(2026, 7, 3)
        val quotes = listOf(
            quote(bcv, eur, ves, "41.00", older),
            quote(eurBcv, eur, ves, "40.00", newer),
        )

        val found = service.latestCrossRate(quotes, official, eur, ves)

        assertRate(found, strong = eur, weak = ves, weakPerStrong = "40.00", date = newer)
    }

    @Test
    fun `a newer inverted quote beats an older direct one`() {
        val older = LocalDate(2026, 7, 1)
        val newer = LocalDate(2026, 7, 2)
        val quotes = listOf(
            quote(bcv, usd, ves, "38.50", older),
            quote(bcv, ves, usd, "0.025", newer),
        )

        val found = service.latestCrossRate(quotes, official, usd, ves)

        assertRate(found, strong = usd, weak = ves, weakPerStrong = "40.00", date = newer)
    }

    @Test
    fun `a stablecoin pair has no official rate`() {
        val day = LocalDate(2026, 7, 2)
        // The Binance feed is stored against USD, so nothing official ever mentions USDT.
        val quotes = listOf(
            quote(bcv, usd, ves, "38.50", day),
            quote(binance, usd, ves, "52.00", day),
        )

        assertNull(service.latestCrossRate(quotes, official, usdt, ves))
    }

    @Test
    fun `quotes from unofficial sources are ignored`() {
        val day = LocalDate(2026, 7, 2)
        val quotes = listOf(quote(paralelo, usd, ves, "52.00", day))

        assertNull(service.latestCrossRate(quotes, official, usd, ves))
    }

    @Test
    fun `an unrelated pair is not mistaken for the asked one`() {
        val day = LocalDate(2026, 7, 2)
        val quotes = listOf(quote(bcv, usd, ves, "38.50", day))

        assertNull(service.latestCrossRate(quotes, official, eur, ves))
    }

    @Test
    fun `no quotes means no rate`() {
        assertNull(service.latestCrossRate(emptyList(), official, usd, ves))
    }

    @Test
    fun `asking for a currency against itself finds nothing`() {
        val quotes = listOf(quote(bcv, usd, ves, "38.50", LocalDate(2026, 7, 2)))

        assertNull(service.latestCrossRate(quotes, official, usd, usd))
    }
}
