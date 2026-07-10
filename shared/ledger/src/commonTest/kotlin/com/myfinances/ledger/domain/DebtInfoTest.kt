package com.myfinances.ledger.domain

import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Covers DebtInfo's status/settledAt lifecycle invariant and settle/reopen transitions. */
class DebtInfoTest {

    private val now = Instant.fromEpochSeconds(1_700_000_000L)

    @Test
    fun `OPEN with null settledAt constructs`() {
        val debt = DebtInfo(
            direction = DebtDirection.OWE,
            counterpartyName = "Alice",
            status = DebtStatus.OPEN,
            settledAt = null,
        )
        assertEquals(DebtStatus.OPEN, debt.status)
        assertNull(debt.settledAt)
    }

    @Test
    fun `SETTLED with non-null settledAt constructs`() {
        val debt = DebtInfo(
            direction = DebtDirection.OWED_TO_ME,
            counterpartyName = "Bob",
            status = DebtStatus.SETTLED,
            settledAt = now,
        )
        assertEquals(DebtStatus.SETTLED, debt.status)
        assertEquals(now, debt.settledAt)
    }

    @Test
    fun `SETTLED with null settledAt is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            DebtInfo(
                direction = DebtDirection.OWE,
                counterpartyName = "Alice",
                status = DebtStatus.SETTLED,
                settledAt = null,
            )
        }
    }

    @Test
    fun `OPEN with non-null settledAt is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            DebtInfo(
                direction = DebtDirection.OWE,
                counterpartyName = "Alice",
                status = DebtStatus.OPEN,
                settledAt = now,
            )
        }
    }

    @Test
    fun `blank counterpartyName is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            DebtInfo(
                direction = DebtDirection.OWE,
                counterpartyName = "",
                status = DebtStatus.OPEN,
                settledAt = null,
            )
        }
    }

    @Test
    fun `whitespace-only counterpartyName is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            DebtInfo(
                direction = DebtDirection.OWE,
                counterpartyName = "   ",
                status = DebtStatus.OPEN,
                settledAt = null,
            )
        }
    }

    @Test
    fun `settle transitions OPEN to SETTLED and sets settledAt`() {
        val open = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.OPEN, null)

        val settled = open.settle(at = now)

        assertEquals(DebtStatus.SETTLED, settled.status)
        assertEquals(now, settled.settledAt)
    }

    @Test
    fun `reopen transitions SETTLED to OPEN and clears settledAt`() {
        val settled = DebtInfo(DebtDirection.OWE, "Alice", DebtStatus.SETTLED, now)

        val reopened = settled.reopen()

        assertEquals(DebtStatus.OPEN, reopened.status)
        assertNull(reopened.settledAt)
    }
}
