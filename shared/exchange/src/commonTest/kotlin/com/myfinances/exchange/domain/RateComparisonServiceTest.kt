package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RateComparisonServiceTest {

    private val service = RateComparisonService()
    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val eur = CurrencyCode("EUR")
    private val date = LocalDate(2024, 6, 1)

    @Test
    fun `percentageDifference is positive when compared is higher than base`() {
        val result = service.percentageDifference(
            base = BigDecimal.parseString("38.10"),
            compared = BigDecimal.parseString("51.20"),
        )
        assertTrue(result > BigDecimal.ZERO)
        // (51.20 - 38.10) / 38.10 * 100 ~= 34.383...
        assertEquals(0, BigDecimal.parseString("34.383202").compareTo(result.roundTo(6L)))
    }

    @Test
    fun `percentageDifference is negative when compared is lower than base`() {
        val result = service.percentageDifference(
            base = BigDecimal.parseString("51.20"),
            compared = BigDecimal.parseString("38.10"),
        )
        assertTrue(result < BigDecimal.ZERO)
    }

    @Test
    fun `percentageDifference is zero for equal rates`() {
        val result = service.percentageDifference(
            base = BigDecimal.parseString("38.10"),
            compared = BigDecimal.parseString("38.10"),
        )
        assertEquals(0, BigDecimal.ZERO.compareTo(result))
    }

    @Test
    fun `percentageDifference throws for non-positive base`() {
        assertFailsWith<IllegalArgumentException> {
            service.percentageDifference(BigDecimal.ZERO, BigDecimal.parseString("10"))
        }
    }

    @Test
    fun `compare delegates to percentageDifference using quote rates`() {
        val bcv = quote("default-bcv", usd, ves, "38.10")
        val paralelo = quote("default-paralelo", usd, ves, "51.20")
        val result = service.compare(bcv, paralelo)
        assertTrue(result > BigDecimal.ZERO)
    }

    @Test
    fun `compare throws for mismatched currency pairs`() {
        val usdVes = quote("default-bcv", usd, ves, "38.10")
        val eurVes = quote("default-eur-bcv", eur, ves, "41.00")
        assertFailsWith<IllegalArgumentException> {
            service.compare(usdVes, eurVes)
        }
    }

    private fun quote(sourceId: String, base: CurrencyCode, quoteCurrency: CurrencyCode, rate: String) =
        ExchangeRateQuote(
            id = "$sourceId-$date",
            sourceId = sourceId,
            baseCurrency = base,
            quoteCurrency = quoteCurrency,
            rate = BigDecimal.parseString(rate),
            effectiveDate = date,
        )

    private fun BigDecimal.roundTo(scale: Long) = this.roundToDigitPositionAfterDecimalPoint(
        scale,
        com.ionspin.kotlin.bignum.decimal.RoundingMode.ROUND_HALF_TO_EVEN,
    )
}
