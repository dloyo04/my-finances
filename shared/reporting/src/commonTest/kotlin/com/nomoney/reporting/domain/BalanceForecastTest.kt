package com.nomoney.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BalanceForecastTest {
    private val today = LocalDate(2026, 1, 25)
    private fun usd(value: String) = Money(BigDecimal.parseString(value), CurrencyCode("USD"))
    private fun flow(date: String, value: String, reserve: String? = null) =
        ScheduledCashFlow(LocalDate.parse(date), usd(value), reserve)

    @Test
    fun `balances include pending flows through each horizon across month end`() {
        val plan = forecastBalance(today, usd("100"), listOf(
            flow("2026-02-25", "-100"), flow("2026-02-24", "-5.25"),
            flow("2026-02-09", "40"), flow("2026-02-01", "-10"),
            flow("2026-01-25", "-1"),
        ))
        assertEquals(mapOf(7 to usd("89"), 15 to usd("129"), 30 to usd("123.75")), plan.balances)
    }

    @Test
    fun `later income cannot cover a prior shortfall or increase cash on hand`() {
        val rent = flow("2026-02-02", "-120")
        val early = flow("2026-02-01", "50")
        val late = flow("2026-02-03", "50")
        assertEquals(usd("30"), forecastBalance(today, usd("100"), listOf(rent, early)).availableToday)
        assertEquals(usd("0"), forecastBalance(today, usd("100"), listOf(rent, late)).availableToday)
        assertEquals(usd("100"), forecastBalance(today, usd("100"), listOf(early)).availableToday)
    }

    @Test
    fun `goal and budget reserves cover only their own payments and only once`() {
        val plan = forecastBalance(today, usd("100"), listOf(
            flow("2026-01-27", "-20", "food"), flow("2026-01-28", "-15", "food"),
        ), mapOf("goal" to usd("40"), "food" to usd("30")))
        assertEquals(usd("25"), plan.availableToday)
        assertEquals(usd("65"), plan.balances[7])
    }

    @Test
    fun `a missing exchange quote cannot silently mix currencies`() {
        val euros = Money(BigDecimal.ONE, CurrencyCode("EUR"))
        assertFailsWith<IllegalArgumentException> {
            forecastBalance(today, usd("50"), listOf(ScheduledCashFlow(today, euros)))
        }
    }
}
