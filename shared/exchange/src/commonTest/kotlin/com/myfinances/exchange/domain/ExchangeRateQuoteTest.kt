package com.myfinances.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExchangeRateQuoteTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val date = LocalDate(2024, 6, 1)

    @Test
    fun `quote with valid data is created successfully`() {
        val quote = ExchangeRateQuote(
            id = "q1",
            sourceId = "s1",
            baseCurrency = usd,
            quoteCurrency = ves,
            rate = BigDecimal.fromDouble(38.10),
            effectiveDate = date,
        )
        assertEquals("q1", quote.id)
        assertEquals(usd, quote.baseCurrency)
        assertEquals(ves, quote.quoteCurrency)
    }

    @Test
    fun `quote with rate zero throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            ExchangeRateQuote(
                id = "q1",
                sourceId = "s1",
                baseCurrency = usd,
                quoteCurrency = ves,
                rate = BigDecimal.ZERO,
                effectiveDate = date,
            )
        }
    }

    @Test
    fun `quote with negative rate throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            ExchangeRateQuote(
                id = "q1",
                sourceId = "s1",
                baseCurrency = usd,
                quoteCurrency = ves,
                rate = BigDecimal.fromDouble(-1.0),
                effectiveDate = date,
            )
        }
    }

    @Test
    fun `quote with base equal to quote currency throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            ExchangeRateQuote(
                id = "q1",
                sourceId = "s1",
                baseCurrency = usd,
                quoteCurrency = usd,
                rate = BigDecimal.ONE,
                effectiveDate = date,
            )
        }
    }
}
