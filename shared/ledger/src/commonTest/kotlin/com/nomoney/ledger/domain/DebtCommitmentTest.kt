package com.nomoney.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DebtCommitmentTest {
    private fun decimal(value: String) = BigDecimal.parseString(value)
    private fun money(value: String, currency: String = "USD") = Money(decimal(value), CurrencyCode(currency))
    private fun assertAmount(value: String, actual: Money, currency: String = "USD") {
        assertEquals(CurrencyCode(currency), actual.currency)
        assertEquals(0, actual.amount.compareTo(decimal(value)))
    }

    private fun commitment(direction: DebtDirection = DebtDirection.OWE) =
        DebtCommitment("debt", direction, "Alex", money("100"))

    private fun movement(id: String, kind: DebtMovementKind, value: String) = DebtMovement(
        id, "debt", "entry-$id", kind, money(value), money(value),
    )

    private fun foreign(actual: String, equivalent: String, rate: String, quote: String = "USD") =
        DebtMovement(
            "movement", "debt", "entry", DebtMovementKind.REPAYMENT,
            money(actual, "EUR"), money(equivalent, quote),
            ConfirmedDebtRate(CurrencyCode("EUR"), CurrencyCode(quote), decimal(rate)),
        )

    @Test
    fun `commitment alone has no delivered or repaid movement`() {
        val position = commitment().position(emptyList())
        assertAmount("100", position.promised)
        assertAmount("100", position.undelivered)
        assertAmount("0", position.delivered)
        assertAmount("0", position.repaid)
        assertAmount("0", position.outstanding)
        assertAmount("0", position.credit)
    }

    @Test
    fun `partial deliveries and repayments separate promise from actual debt in either direction`() {
        for (direction in DebtDirection.entries) {
            val debt = commitment(direction)
            val delivery = movement("delivery", DebtMovementKind.DELIVERY, "40")
            val repayment = movement("repayment", DebtMovementKind.REPAYMENT, "10")
            val position = debt.position(listOf(delivery, repayment))
            assertEquals(direction, debt.direction)
            assertEquals("entry-delivery", delivery.ledgerEntryId)
            assertEquals("entry-repayment", repayment.ledgerEntryId)
            assertAmount("100", position.promised)
            assertAmount("40", position.delivered)
            assertAmount("10", position.repaid)
            assertAmount("60", position.undelivered)
            assertAmount("30", position.outstanding)
            assertAmount("0", position.credit)
        }
    }

    @Test
    fun `excess repayment is separate credit not negative outstanding`() {
        val position = commitment().position(listOf(
            movement("delivery", DebtMovementKind.DELIVERY, "40"),
            movement("repayment", DebtMovementKind.REPAYMENT, "50"),
        ))
        assertAmount("0", position.outstanding)
        assertAmount("10", position.credit)
        assertAmount("60", position.undelivered)
    }

    @Test
    fun `foreign commitment and duplicate movement identities are rejected`() {
        val item = movement("one", DebtMovementKind.DELIVERY, "40")
        assertFailsWith<IllegalArgumentException> { commitment().position(listOf(item.copy(commitmentId = "other"))) }
        assertFailsWith<IllegalArgumentException> { commitment().position(listOf(item, item)) }
        assertFailsWith<IllegalArgumentException> { item.copy(ledgerEntryId = " ") }
        assertFailsWith<IllegalArgumentException> { commitment().position(listOf(item.copy(commitmentAmount = money("40", "EUR"), actualAmount = money("40", "EUR")))) }
    }

    @Test
    fun `same currency movement keeps equal confirmed values and no rate`() {
        val item = movement("one", DebtMovementKind.DELIVERY, "40")
        assertAmount("40", item.actualAmount)
        assertAmount("40", item.commitmentAmount)
        assertEquals(null, item.confirmedRate)
        assertAmount("40", commitment().position(listOf(item)).delivered)
    }

    @Test
    fun `same currency mismatch and unnecessary rate are rejected`() {
        val item = movement("one", DebtMovementKind.DELIVERY, "40")
        assertFailsWith<IllegalArgumentException> { item.copy(commitmentAmount = money("41")) }
        assertFailsWith<IllegalArgumentException> {
            item.copy(confirmedRate = ConfirmedDebtRate(CurrencyCode("EUR"), CurrencyCode("USD"), decimal("1")))
        }
    }

    @Test
    fun `confirmed foreign payment retains rate and equivalent and uses equivalent for outstanding`() {
        val item = foreign("10", "12.50", "1.25")
        val position = commitment().position(listOf(movement("delivery", DebtMovementKind.DELIVERY, "40"), item))
        assertAmount("10", item.actualAmount, "EUR")
        assertAmount("12.50", item.commitmentAmount)
        assertEquals(0, item.confirmedRate!!.rate.compareTo(decimal("1.25")))
        assertAmount("27.50", position.outstanding)
    }

    @Test
    fun `foreign conversion rounds half even at quote currency scale`() {
        assertAmount("1.00", foreign("1", "1.00", "1.005").commitmentAmount)
        assertAmount("1.02", foreign("1", "1.02", "1.015").commitmentAmount)
        assertAmount("2", foreign("1", "2", "2.5", "JPY").commitmentAmount, "JPY")
        assertAmount("1.234", foreign("1", "1.234", "1.2345", "KWD").commitmentAmount, "KWD")
        assertAmount("1.236", foreign("1", "1.236", "1.2355", "KWD").commitmentAmount, "KWD")
    }

    @Test
    fun `foreign conversion rounds exact product only once at boundary`() {
        assertAmount("1.01", foreign("1", "1.01", "1.005000001").commitmentAmount)
        assertFailsWith<IllegalArgumentException> { foreign("1", "1.00", "1.005000001") }
    }

    @Test
    fun `foreign inconsistencies and invalid rates are rejected`() {
        val item = foreign("10", "12.50", "1.25")
        assertFailsWith<IllegalArgumentException> { foreign("10", "12.51", "1.25") }
        assertFailsWith<IllegalArgumentException> { item.copy(confirmedRate = null) }
        assertFailsWith<IllegalArgumentException> {
            item.copy(confirmedRate = ConfirmedDebtRate(CurrencyCode("USD"), CurrencyCode("EUR"), decimal("1.25")))
        }
        assertFailsWith<IllegalArgumentException> { ConfirmedDebtRate(CurrencyCode("EUR"), CurrencyCode("USD"), decimal("0")) }
        assertFailsWith<IllegalArgumentException> { ConfirmedDebtRate(CurrencyCode("EUR"), CurrencyCode("EUR"), decimal("1")) }
    }
}
