package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LedgerEntryTest {

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val now = Instant.fromEpochSeconds(1_700_000_000L)
    private val accountId = "acc-1"
    private val accountId2 = "acc-2"

    // -------------------------------------------------------------------------
    // Posting invariants
    // -------------------------------------------------------------------------

    @Test
    fun `posting amount must not be zero (CC-01)`() {
        assertFailsWith<IllegalArgumentException> {
            Posting(
                id = "p1",
                ledgerEntryId = "e1",
                accountId = accountId,
                amount = BigDecimal.ZERO,
                currency = usd,
            )
        }
    }

    @Test
    fun `posting allows positive amount (income)`() {
        val posting = Posting(
            id = "p1",
            ledgerEntryId = "e1",
            accountId = accountId,
            amount = BigDecimal.fromInt(100),
            currency = usd,
        )
        assertTrue(posting.amount > BigDecimal.ZERO)
    }

    @Test
    fun `posting allows negative amount (expense)`() {
        val posting = Posting(
            id = "p1",
            ledgerEntryId = "e1",
            accountId = accountId,
            amount = BigDecimal.fromInt(-100),
            currency = usd,
        )
        assertTrue(posting.amount < BigDecimal.ZERO)
    }

    // -------------------------------------------------------------------------
    // EntryType enum
    // -------------------------------------------------------------------------

    @Test
    fun `all four entry types exist`() {
        val types = EntryType.entries
        assertTrue(EntryType.INCOME in types)
        assertTrue(EntryType.EXPENSE in types)
        assertTrue(EntryType.TRANSFER in types)
        assertTrue(EntryType.ADJUSTMENT in types)
    }

    // -------------------------------------------------------------------------
    // isEconomicEvent derivation (R-TXN-05, R-TRF-03, design R3/R4)
    // -------------------------------------------------------------------------

    @Test
    fun `income entry isEconomicEvent = true`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        assertTrue(entry.isEconomicEvent)
    }

    @Test
    fun `expense entry isEconomicEvent = true`() {
        val entry = buildEntry(EntryType.EXPENSE, listOf(posting(accountId, BigDecimal.fromInt(-200))))
        assertTrue(entry.isEconomicEvent)
    }

    @Test
    fun `transfer entry isEconomicEvent = false (R3)`() {
        val entry = buildEntry(
            EntryType.TRANSFER,
            listOf(
                posting(accountId, BigDecimal.fromInt(-500)),
                posting(accountId2, BigDecimal.fromInt(500)),
            ),
        )
        assertFalse(entry.isEconomicEvent)
    }

    @Test
    fun `adjustment entry isEconomicEvent = false (R4)`() {
        val entry = buildEntry(EntryType.ADJUSTMENT, listOf(posting(accountId, BigDecimal.fromInt(50))))
        assertFalse(entry.isEconomicEvent)
    }

    // -------------------------------------------------------------------------
    // Posting cardinality invariants (R-TXN-06, R-TXN-07)
    // -------------------------------------------------------------------------

    @Test
    fun `income entry with exactly 1 posting is valid`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        assertEquals(1, entry.postings.size)
    }

    @Test
    fun `income entry with 2 postings throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.INCOME,
                listOf(
                    posting(accountId, BigDecimal.fromInt(100)),
                    posting(accountId2, BigDecimal.fromInt(100)),
                ),
            )
        }
    }

    @Test
    fun `expense entry with exactly 1 posting is valid`() {
        val entry = buildEntry(EntryType.EXPENSE, listOf(posting(accountId, BigDecimal.fromInt(-100))))
        assertEquals(1, entry.postings.size)
    }

    @Test
    fun `expense entry with 0 postings throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(EntryType.EXPENSE, emptyList())
        }
    }

    @Test
    fun `transfer entry with exactly 2 postings is valid (R-TXN-06)`() {
        val entry = buildEntry(
            EntryType.TRANSFER,
            listOf(
                posting(accountId, BigDecimal.fromInt(-500)),
                posting(accountId2, BigDecimal.fromInt(500)),
            ),
        )
        assertEquals(2, entry.postings.size)
    }

    @Test
    fun `transfer entry with 1 posting throws (R-TXN-06)`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(EntryType.TRANSFER, listOf(posting(accountId, BigDecimal.fromInt(-500))))
        }
    }

    @Test
    fun `transfer entry with 3 postings throws (R-TXN-06)`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.TRANSFER,
                listOf(
                    posting(accountId, BigDecimal.fromInt(-500)),
                    posting(accountId2, BigDecimal.fromInt(300)),
                    posting("acc-3", BigDecimal.fromInt(200)),
                ),
            )
        }
    }

    @Test
    fun `adjustment entry with exactly 1 posting is valid`() {
        val entry = buildEntry(EntryType.ADJUSTMENT, listOf(posting(accountId, BigDecimal.fromInt(50))))
        assertEquals(1, entry.postings.size)
    }

    @Test
    fun `adjustment entry with 2 postings throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.ADJUSTMENT,
                listOf(
                    posting(accountId, BigDecimal.fromInt(50)),
                    posting(accountId2, BigDecimal.fromInt(50)),
                ),
            )
        }
    }

    // -------------------------------------------------------------------------
    // categoryId constraints (R-TXN-07: transfer/adjustment must not have category)
    // -------------------------------------------------------------------------

    @Test
    fun `transfer with categoryId throws (R-TXN-07)`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.TRANSFER,
                listOf(
                    posting(accountId, BigDecimal.fromInt(-200)),
                    posting(accountId2, BigDecimal.fromInt(200)),
                ),
                categoryId = "cat-1",
            )
        }
    }

    @Test
    fun `adjustment with categoryId throws (R-TXN-07)`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.ADJUSTMENT,
                listOf(posting(accountId, BigDecimal.fromInt(50))),
                categoryId = "cat-1",
            )
        }
    }

    @Test
    fun `income entry with null categoryId is allowed`() {
        val entry = buildEntry(
            EntryType.INCOME,
            listOf(posting(accountId, BigDecimal.fromInt(100))),
            categoryId = null,
        )
        assertNull(entry.categoryId)
    }

    @Test
    fun `expense entry with categoryId is allowed`() {
        val entry = buildEntry(
            EntryType.EXPENSE,
            listOf(posting(accountId, BigDecimal.fromInt(-100))),
            categoryId = "cat-food",
        )
        assertEquals("cat-food", entry.categoryId)
    }

    // -------------------------------------------------------------------------
    // v2-readiness fields (R-V2-01, CC-08)
    // -------------------------------------------------------------------------

    @Test
    fun `v2 fields default to correct values`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        assertNull(entry.externalId)
        assertEquals(ReconciliationStatus.UNRECONCILED, entry.reconciliationStatus)
        assertEquals(SourceOfEntry.MANUAL, entry.sourceOfEntry)
        assertNull(entry.recurringOccurrenceId)
    }

    @Test
    fun `reconciliation status can be set`() {
        val entry = buildEntry(
            EntryType.INCOME,
            listOf(posting(accountId, BigDecimal.fromInt(100))),
        ).copy(reconciliationStatus = ReconciliationStatus.RECONCILED)
        assertEquals(ReconciliationStatus.RECONCILED, entry.reconciliationStatus)
    }

    @Test
    fun `sourceOfEntry can be set to recurring`() {
        val entry = buildEntry(
            EntryType.INCOME,
            listOf(posting(accountId, BigDecimal.fromInt(100))),
        ).copy(sourceOfEntry = SourceOfEntry.RECURRING)
        assertEquals(SourceOfEntry.RECURRING, entry.sourceOfEntry)
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun posting(accountId: String, amount: BigDecimal) = Posting(
        id = "p-${accountId}-${amount.toStringExpanded()}",
        ledgerEntryId = "e-test",
        accountId = accountId,
        amount = amount,
        currency = usd,
    )

    private fun buildEntry(
        entryType: EntryType,
        postings: List<Posting>,
        categoryId: String? = null,
    ) = LedgerEntry(
        id = "e-test",
        entryType = entryType,
        postings = postings,
        occurredAt = now,
        recordedAt = now,
        payee = null,
        note = null,
        categoryId = categoryId,
        incomeSourceId = null,
    )
}
