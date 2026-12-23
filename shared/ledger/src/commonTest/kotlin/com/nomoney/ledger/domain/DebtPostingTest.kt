package com.nomoney.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class DebtPostingTest {
    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private fun money(amount: String, currency: CurrencyCode = usd) = Money(BigDecimal.parseString(amount), currency)
    private val loan = DebtCommitment("loan", DebtDirection.OWE, "Example", money("100"))
    private val delivery = DebtMovement("event", loan.id, "entry", DebtMovementKind.DELIVERY, money("40"), money("40"))

    @Test
    fun `receiving borrowed money and collecting a loan increase cash`() {
        val lender = loan.copy(direction = DebtDirection.OWED_TO_ME)
        val collection = delivery.copy(kind = DebtMovementKind.REPAYMENT)
        for (cash in listOf(loan.cashEntry(delivery), lender.cashEntry(collection))) {
            assertEquals(EntryType.INCOME, cash.entryType)
            assertEquals(0, cash.postings.single().amount.compareTo(money("40").amount))
        }
    }

    @Test
    fun `lending money and paying back a loan decrease cash`() {
        val lender = loan.copy(direction = DebtDirection.OWED_TO_ME)
        val repayment = delivery.copy(kind = DebtMovementKind.REPAYMENT)
        for (cash in listOf(lender.cashEntry(delivery), loan.cashEntry(repayment))) {
            assertEquals(EntryType.EXPENSE, cash.entryType)
            assertEquals(0, cash.postings.single().amount.compareTo(money("-40").amount))
        }
    }

    @Test
    fun `a foreign payment posts only the actual amount to its account`() {
        val payment = delivery.copy(kind = DebtMovementKind.REPAYMENT, actualAmount = money("400", ves),
            confirmedRate = ConfirmedDebtRate(ves, usd, BigDecimal.parseString("0.1")))
        val cash = loan.cashEntry(payment)
        assertEquals(Posting("post", "entry", "account", money("-400", ves).amount, ves), cash.postings.single())
        assertEquals(null, cash.debtInfo)
        assertFailsWith<IllegalArgumentException> { loan.cashEntry(payment.copy(commitmentId = "other")) }
        assertFailsWith<IllegalArgumentException> { loan.copy(promised = money("100", ves)).cashEntry(payment) }
    }

    private fun DebtCommitment.cashEntry(event: DebtMovement) = cashEntryFor(
        event, "account", "post", Instant.DISTANT_PAST, Instant.DISTANT_PAST,
    )
}
