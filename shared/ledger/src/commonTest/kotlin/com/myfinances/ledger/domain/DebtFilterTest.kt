package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Covers QW-S6 — null debtInfo is always included except under ONLY_DEBT (backward compat). */
class DebtFilterTest {

    private val now = Instant.fromEpochSeconds(1_700_000_000L)

    private fun entry(debtInfo: DebtInfo? = null) = LedgerEntry(
        id = "e-1",
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(
                id = "p-1",
                ledgerEntryId = "e-1",
                accountId = "acc-1",
                amount = BigDecimal.fromInt(-100),
                currency = CurrencyCode("USD"),
            ),
        ),
        occurredAt = now,
        recordedAt = now,
        debtInfo = debtInfo,
    )

    @Test
    fun `null debtInfo is included under EXCLUDE_DEBT and ALL`() {
        val e = entry()
        assertTrue(e.matchesDebtFilter(DebtFilter.EXCLUDE_DEBT))
        assertTrue(e.matchesDebtFilter(DebtFilter.ALL))
    }

    @Test
    fun `null debtInfo is excluded under ONLY_DEBT`() {
        assertFalse(entry().matchesDebtFilter(DebtFilter.ONLY_DEBT))
    }

    @Test
    fun `debt-marked entry is excluded under EXCLUDE_DEBT and included under ONLY_DEBT and ALL`() {
        val debtEntry = entry(DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null))

        assertFalse(debtEntry.matchesDebtFilter(DebtFilter.EXCLUDE_DEBT))
        assertTrue(debtEntry.matchesDebtFilter(DebtFilter.ONLY_DEBT))
        assertTrue(debtEntry.matchesDebtFilter(DebtFilter.ALL))
    }
}
