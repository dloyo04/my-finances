package com.nomoney.ingestion.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FinancialInsightsTest {
    private fun expense(day: Int, month: Int, value: String, merchant: String = "Café", profile: String = "personal", currency: String = "USD") =
        ExpenseFact(profile, LocalDate(2026, month, day), merchant, Money(BigDecimal.parseString(value), CurrencyCode(currency)))

    @Test fun `monthly comparisons use exact money and never mix currencies or profiles`() {
        val facts = listOf(expense(2, 11, "10.10"), expense(1, 12, "20.20"), expense(1, 12, "99", profile = "work"), expense(1, 12, "80", currency = "VES"))
        val changes = FinancialInsights.monthlyChanges(facts, "personal", LocalDate(2026, 12, 24))
        val usd = changes.single { it.current.currency.value == "USD" }
        assertTrue(usd.current.amount.compareTo(BigDecimal.parseString("20.20")) == 0)
        assertTrue(usd.previous.amount.compareTo(BigDecimal.parseString("10.10")) == 0)
        assertEquals(2, changes.size)
    }

    @Test fun `repeated monthly expenses are candidates not confirmed subscriptions`() {
        val facts = listOf(expense(5, 10, "12"), expense(5, 11, "12"), expense(5, 12, "12"), expense(5, 12, "12", profile = "work"))
        val candidates = FinancialInsights.possibleMonthlyRecurring(facts, "personal")
        assertEquals(1, candidates.size)
        assertEquals(3, candidates.single().dates.size)
    }

    @Test fun `small repeat purchases inside one month do not qualify`() {
        assertTrue(FinancialInsights.possibleMonthlyRecurring(listOf(expense(1, 12, "12"), expense(2, 12, "12"), expense(3, 12, "12")), "personal").isEmpty())
    }
}
