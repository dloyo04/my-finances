package com.nomoney.feature.ledger.debtposition

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtMovementKind
import com.nomoney.ledger.repository.LinkedDebtMovement
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DebtPositionRouteTest {
    private val utc = TimeZone.UTC
    private val occurred = Instant.parse("2025-01-15T13:45:00Z")
    private val amount = Money(BigDecimal.parseString("10"), CurrencyCode("USD"))
    private val link = LinkedDebtMovement(
        DebtMovement("movement", "commitment", "entry", DebtMovementKind.REPAYMENT, amount, amount),
        "account", occurred, 7,
    )

    @Test
    fun `editing retains linked ids amount account and date`() {
        val draft = debtEditDraft(link, utc)
        assertEquals("movement", draft.id)
        assertEquals("entry", draft.ledgerEntryId)
        assertEquals("account", draft.accountId)
        assertEquals(LocalDate(2025, 1, 15), draft.date)
        assertEquals("10", draft.actualAmount)
    }

    @Test
    fun `unchanged date preserves original instant`() {
        assertEquals(occurred, debtOccurredAt(LocalDate(2025, 1, 15), occurred, utc))
    }

    @Test
    fun `changed date uses the selected local day`() {
        assertEquals(Instant.parse("2025-01-16T00:00:00Z"), debtOccurredAt(LocalDate(2025, 1, 16), occurred, utc))
    }
}
