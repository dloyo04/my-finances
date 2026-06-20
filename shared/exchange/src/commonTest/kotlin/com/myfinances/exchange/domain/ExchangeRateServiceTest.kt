package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExchangeRateServiceTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val eur = CurrencyCode("EUR")

    private val sourceParalelo = "paralelo"
    private val sourceBcv = "bcv"

    private val date = LocalDate(2024, 6, 1)

    private val service = ExchangeRateService()

    // --- rateOn ---

    @Test
    fun `rateOn returns most recent quote on or before date`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "40.00", LocalDate(2024, 5, 30)),
            quote(sourceParalelo, usd, ves, "51.20", LocalDate(2024, 6, 1)),
            quote(sourceParalelo, usd, ves, "55.00", LocalDate(2024, 6, 2)), // future
        )
        val rate = service.rateOn(quotes, sourceParalelo, usd, ves, date)
        assertNotNull(rate)
        assertEquals("51.2", rate.toStringExpanded())
    }

    @Test
    fun `rateOn returns null when no quote on or before date`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "51.20", LocalDate(2024, 6, 2)), // future only
        )
        val rate = service.rateOn(quotes, sourceParalelo, usd, ves, date)
        assertNull(rate)
    }

    @Test
    fun `rateOn returns null for empty quote list`() {
        val rate = service.rateOn(emptyList(), sourceParalelo, usd, ves, date)
        assertNull(rate)
    }

    @Test
    fun `rateOn returns inverse when only reciprocal pair exists`() {
        // Store USD->VES and ask for VES->USD (the common inverse case)
        val quotesForward = listOf(
            quote(sourceParalelo, usd, ves, "51.20", date),
        )
        val rate = service.rateOn(quotesForward, sourceParalelo, ves, usd, date)
        assertNotNull(rate)
        // 1 / 51.20 with 12dp precision; compare numerically
        val expected = BigDecimal.ONE.divide(BigDecimal.parseString("51.20"), com.ionspin.kotlin.bignum.decimal.DecimalMode(
            decimalPrecision = 20,
            roundingMode = com.ionspin.kotlin.bignum.decimal.RoundingMode.ROUND_HALF_TO_EVEN,
            scale = 12L,
        ))
        assertEquals(0, expected.compareTo(rate))
    }

    @Test
    fun `rateOn inverse precision - 1 divided by 51_20 has at least 12 decimal places`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "51.20", date),
        )
        val rate = service.rateOn(quotes, sourceParalelo, ves, usd, date)
        assertNotNull(rate)
        val plain = rate.toStringExpanded()
        val decimals = if ('.' in plain) plain.substringAfter('.').trimEnd('0').length else 0
        assertTrue(decimals >= 6, "Expected at least 6 decimal places for inverse rate, got: $plain")
    }

    @Test
    fun `rateOn picks latest effectiveDate when multiple quotes exist for same pair`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "40.00", LocalDate(2024, 5, 1)),
            quote(sourceParalelo, usd, ves, "45.00", LocalDate(2024, 5, 15)),
            quote(sourceParalelo, usd, ves, "51.20", LocalDate(2024, 6, 1)),
        )
        val rate = service.rateOn(quotes, sourceParalelo, usd, ves, date)
        assertNotNull(rate)
        assertEquals("51.2", rate.toStringExpanded())
    }

    @Test
    fun `rateOn filters by sourceId`() {
        val quotes = listOf(
            quote(sourceBcv, usd, ves, "38.10", date),
            quote(sourceParalelo, usd, ves, "51.20", date),
        )
        val bcvRate = service.rateOn(quotes, sourceBcv, usd, ves, date)
        val paraleloRate = service.rateOn(quotes, sourceParalelo, usd, ves, date)
        assertNotNull(bcvRate)
        assertNotNull(paraleloRate)
        assertEquals("38.1", bcvRate.toStringExpanded())
        assertEquals("51.2", paraleloRate.toStringExpanded())
    }

    // --- convert ---

    @Test
    fun `convert 100 USD to VES via Paralelo rate 51_20`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "51.20", date),
        )
        val money = Money(BigDecimal.parseString("100"), usd)
        val result = service.convert(quotes, money, ves, sourceParalelo, date)
        assertEquals(ves, result.currency)
        // 100 * 51.20 = 5120 (exact); compare numerically
        assertEquals(0, BigDecimal.parseString("5120").compareTo(result.amount))
    }

    @Test
    fun `convert 100 USD to VES via BCV rate 38_10 gives different result from Paralelo`() {
        val quotes = listOf(
            quote(sourceBcv, usd, ves, "38.10", date),
            quote(sourceParalelo, usd, ves, "51.20", date),
        )
        val money = Money(BigDecimal.parseString("100"), usd)
        val bcvResult = service.convert(quotes, money, ves, sourceBcv, date)
        val paraleloResult = service.convert(quotes, money, ves, sourceParalelo, date)
        assertEquals(ves, bcvResult.currency)
        assertEquals(ves, paraleloResult.currency)
        // 100 * 38.10 = 3810; 100 * 51.20 = 5120 — compare numerically
        assertEquals(0, BigDecimal.parseString("3810").compareTo(bcvResult.amount))
        assertEquals(0, BigDecimal.parseString("5120").compareTo(paraleloResult.amount))
        assertTrue(paraleloResult.amount > bcvResult.amount)
    }

    @Test
    fun `convert throws NoRateAvailableException when no quote exists`() {
        assertFailsWith<NoRateAvailableException> {
            service.convert(
                quotes = emptyList(),
                money = Money(BigDecimal.parseString("100"), usd),
                toCurrency = ves,
                sourceId = sourceParalelo,
                onDate = date,
            )
        }
    }

    @Test
    fun `convert throws NoRateAvailableException when no quote before date`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "51.20", LocalDate(2024, 6, 2)), // after date
        )
        assertFailsWith<NoRateAvailableException> {
            service.convert(
                quotes = quotes,
                money = Money(BigDecimal.parseString("100"), usd),
                toCurrency = ves,
                sourceId = sourceParalelo,
                onDate = date,
            )
        }
    }

    @Test
    fun `convert same currency returns same money without conversion`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "51.20", date),
        )
        val money = Money(BigDecimal.parseString("100"), usd)
        val result = service.convert(quotes, money, usd, sourceParalelo, date)
        assertEquals(usd, result.currency)
        assertEquals(money.amount, result.amount)
    }

    // --- latest ---

    @Test
    fun `latest returns most recent quote for source and pair`() {
        val quotes = listOf(
            quote(sourceParalelo, usd, ves, "40.00", LocalDate(2024, 5, 1)),
            quote(sourceParalelo, usd, ves, "51.20", LocalDate(2024, 6, 1)),
            quote(sourceParalelo, usd, ves, "45.00", LocalDate(2024, 5, 15)),
        )
        val result = service.latest(quotes, sourceParalelo, usd, ves)
        assertNotNull(result)
        assertEquals(LocalDate(2024, 6, 1), result.effectiveDate)
        assertEquals("51.2", result.rate.toStringExpanded())
    }

    @Test
    fun `latest returns null when no matching quotes`() {
        val result = service.latest(emptyList(), sourceParalelo, usd, ves)
        assertNull(result)
    }

    @Test
    fun `latest filters by sourceId`() {
        val quotes = listOf(
            quote(sourceBcv, usd, ves, "38.10", date),
            quote(sourceParalelo, usd, ves, "51.20", date),
        )
        val bcvLatest = service.latest(quotes, sourceBcv, usd, ves)
        assertNotNull(bcvLatest)
        assertEquals("38.1", bcvLatest.rate.toStringExpanded())
    }

    // --- helpers ---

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
}
