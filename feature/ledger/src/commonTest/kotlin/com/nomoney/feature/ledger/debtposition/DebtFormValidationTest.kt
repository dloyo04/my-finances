package com.nomoney.feature.ledger.debtposition

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.ConfirmedDebtRate
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class DebtFormValidationTest {
    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val date = LocalDate(2025, 1, 15)
    private val commitment = DebtCommitment("debt", DebtDirection.OWE, "Ana", Money(BigDecimal.parseString("100"), usd))
    private val account = DebtAccountOption("account", "Banco", eur)
    private fun draft() = DebtMovementDraft("movement", "entry", "account", date, "10", "12", "1.2")

    @Test
    fun `cross currency amounts and confirmed rate produce a linked movement`() {
        val result = assertIs<DebtFormResult.Valid<DebtMovementSubmission>>(
            validateDebtMovement(draft(), commitment, DebtMovementKind.REPAYMENT, listOf(account), date),
        )
        assertEquals("account", result.value.accountId)
        assertEquals(date, result.value.date)
        assertEquals("entry", result.value.movement.ledgerEntryId)
        assertEquals(0, result.value.movement.actualAmount.amount.compareTo(BigDecimal.parseString("10")))
        assertEquals(0, result.value.movement.commitmentAmount.amount.compareTo(BigDecimal.parseString("12")))
        assertEquals(0, result.value.movement.confirmedRate!!.rate.compareTo(BigDecimal.parseString("1.2")))
    }

    @Test
    fun `inconsistent equivalent is rejected`() {
        assertIs<DebtFormResult.Invalid>(validateDebtMovement(draft().copy(commitmentAmount = "13"), commitment, DebtMovementKind.REPAYMENT, listOf(account), date))
    }

    @Test
    fun `cross currency movement requires confirmed rate`() {
        assertIs<DebtFormResult.Invalid>(validateDebtMovement(draft().copy(rate = ""), commitment, DebtMovementKind.DELIVERY, listOf(account), date))
    }

    @Test
    fun `calculated equivalent requires explicit confirmation and uses currency rounding`() {
        val pending = draft().copy(actualAmount = "10", rate = "1.2345", commitmentAmount = "")
        assertIs<DebtFormResult.Invalid>(validateDebtMovement(pending, commitment, DebtMovementKind.DELIVERY, listOf(account), date))
        val confirmed = confirmDebtEquivalent(pending, commitment, listOf(account))
        val result = assertIs<DebtFormResult.Valid<DebtMovementSubmission>>(
            validateDebtMovement(confirmed, commitment, DebtMovementKind.DELIVERY, listOf(account), date),
        )
        assertEquals(0, result.value.movement.commitmentAmount.amount.compareTo(BigDecimal.parseString("12.34")))
        assertIs<DebtFormResult.Invalid>(validateDebtMovement(changeDebtRate(confirmed, "1.3"), commitment, DebtMovementKind.DELIVERY, listOf(account), date))
    }

    @Test
    fun `confirmed calculated equivalent works for delivery and repayment`() {
        val pending = draft().copy(commitmentAmount = "")
        val confirmed = confirmDebtEquivalent(pending, commitment, listOf(account))
        for (kind in listOf(DebtMovementKind.DELIVERY, DebtMovementKind.REPAYMENT)) {
            val result = assertIs<DebtFormResult.Valid<DebtMovementSubmission>>(
                validateDebtMovement(confirmed, commitment, kind, listOf(account), date),
            )
            assertEquals(kind, result.value.movement.kind)
            assertEquals(0, result.value.movement.commitmentAmount.amount.compareTo(BigDecimal.parseString("12")))
            assertEquals(0, result.value.movement.confirmedRate!!.rate.compareTo(BigDecimal.parseString("1.2")))
        }
    }

    @Test
    fun `unavailable suggestion does not invent a rate or overwrite an edit`() {
        val pending = draft().copy(rate = "", commitmentAmount = "")
        assertEquals(pending, applyDebtRateSuggestion(pending, null))
        assertEquals("1.25", applyDebtRateSuggestion(pending, "1.25").rate)
        assertEquals(draft(), applyDebtRateSuggestion(draft(), "1.25"))
    }

    @Test
    fun `same currency movement keeps both confirmed amounts and no rate`() {
        val sameAccount = account.copy(currency = usd)
        val result = assertIs<DebtFormResult.Valid<DebtMovementSubmission>>(
            validateDebtMovement(draft().copy(commitmentAmount = "", rate = ""), commitment, DebtMovementKind.DELIVERY, listOf(sameAccount), date),
        )
        assertEquals(null, result.value.movement.confirmedRate)
        assertEquals(DebtMovementKind.DELIVERY, result.value.movement.kind)
        assertEquals(0, result.value.movement.actualAmount.amount.compareTo(result.value.movement.commitmentAmount.amount))
    }

    @Test
    fun `missing account and future date cannot produce a submission`() {
        assertIs<DebtFormResult.Invalid>(validateDebtMovement(draft().copy(accountId = "missing"), commitment, DebtMovementKind.REPAYMENT, listOf(account), date))
        assertIs<DebtFormResult.Invalid>(validateDebtMovement(draft().copy(date = LocalDate(2025, 1, 16)), commitment, DebtMovementKind.REPAYMENT, listOf(account), date))
    }

    @Test
    fun `preview calculates exact multiplication and rounds once`() {
        val expected = expectedDebtEquivalent(draft().copy(actualAmount = "10", rate = "1.2345"), commitment, listOf(account))!!
        assertEquals(usd, expected.currency)
        assertEquals(0, expected.amount.compareTo(BigDecimal.parseString("12.34")))
    }

    @Test
    fun `preview is absent for missing invalid or nonpositive input`() {
        for (changed in listOf(draft().copy(rate = ""), draft().copy(rate = "0"), draft().copy(actualAmount = "no"), draft().copy(actualAmount = "0"), draft().copy(accountId = "missing"))) {
            assertNull(expectedDebtEquivalent(changed, commitment, listOf(account)))
        }
    }

    @Test
    fun `cross currency confirmation remains mandatory after a preview`() {
        val changed = draft().copy(commitmentAmount = "")
        assertEquals(0, expectedDebtEquivalent(changed, commitment, listOf(account))!!.amount.compareTo(BigDecimal.parseString("12")))
        assertIs<DebtFormResult.Invalid>(validateDebtMovement(changed, commitment, DebtMovementKind.REPAYMENT, listOf(account), date))
    }

    @Test
    fun `changing account currency clears amounts and rate and hides preview`() {
        val sameAccount = DebtAccountOption("same", "Efectivo", usd)
        val changed = selectDebtAccount(draft(), account, sameAccount, commitment.promised.currency)
        assertEquals("same", changed.accountId)
        assertEquals("", changed.actualAmount)
        assertEquals("", changed.commitmentAmount)
        assertEquals("", changed.rate)
        assertNull(expectedDebtEquivalent(changed, commitment, listOf(account, sameAccount)))
    }

    @Test
    fun `changing amount or rate requires a new equivalent confirmation`() {
        assertEquals("", changeDebtActualAmount(draft(), "11").commitmentAmount)
        assertEquals("", changeDebtRate(draft(), "1.3").commitmentAmount)
    }

    @Test
    fun `preview uses the destination currency rounding`() {
        val jpy = CurrencyCode("JPY")
        val yenCommitment = commitment.copy(promised = Money(BigDecimal.parseString("100"), jpy))
        val expected = expectedDebtEquivalent(draft().copy(actualAmount = "10", rate = "1.25"), yenCommitment, listOf(account))!!
        assertEquals(jpy, expected.currency)
        assertEquals(0, expected.amount.compareTo(BigDecimal.parseString("12")))
    }

    @Test
    fun `same currency account ignores stale hidden exchange fields`() {
        val sameAccount = account.copy(currency = usd)
        val result = assertIs<DebtFormResult.Valid<DebtMovementSubmission>>(
            validateDebtMovement(draft(), commitment, DebtMovementKind.DELIVERY, listOf(sameAccount), date),
        )
        assertNull(result.value.movement.confirmedRate)
        assertEquals(0, result.value.movement.actualAmount.amount.compareTo(result.value.movement.commitmentAmount.amount))
    }

    @Test
    fun `rate helper rejects a different base currency`() {
        val rate = ConfirmedDebtRate(eur, usd, BigDecimal.parseString("1.2"))
        assertFailsWith<IllegalArgumentException> { rate.equivalent(Money(BigDecimal.parseString("10"), usd)) }
    }

    @Test
    fun `creation validates name and positive amount without a ledger movement`() {
        val draft = DebtCreationDraft("new", DebtDirection.OWED_TO_ME, " Ana ", usd, "25")
        val result = assertIs<DebtFormResult.Valid<DebtCommitment>>(validateDebtCreation(draft))
        assertEquals("Ana", result.value.counterpartyName)
        assertEquals(DebtDirection.OWED_TO_ME, result.value.direction)
        assertIs<DebtFormResult.Invalid>(validateDebtCreation(draft.copy(amount = "0")))
        assertIs<DebtFormResult.Invalid>(validateDebtCreation(draft.copy(counterpartyName = " ")))
    }

    @Test
    fun `editing commitment rejects amount below delivered while allowing equal or higher amount`() {
        val delivered = Money(BigDecimal.parseString("40.00"), usd)
        val draft = DebtCreationDraft("debt", DebtDirection.OWE, "Gabriela", usd, "39.99")
        assertIs<DebtFormResult.Invalid>(validateDebtEdit(draft, delivered))
        val exact = assertIs<DebtFormResult.Valid<DebtCommitment>>(validateDebtEdit(draft.copy(amount = "40.00"), delivered))
        assertEquals(0, exact.value.promised.amount.compareTo(BigDecimal.parseString("40.00")))
        val higher = assertIs<DebtFormResult.Valid<DebtCommitment>>(validateDebtEdit(draft.copy(amount = "75.00"), delivered))
        assertEquals("Gabriela", higher.value.counterpartyName)
    }
}
