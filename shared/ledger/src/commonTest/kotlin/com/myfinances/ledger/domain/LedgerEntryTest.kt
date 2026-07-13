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
    fun `posting amount must not be zero`() {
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
    // isEconomicEvent derivation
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
    fun `transfer entry isEconomicEvent = false`() {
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
    fun `adjustment entry isEconomicEvent = false`() {
        val entry = buildEntry(EntryType.ADJUSTMENT, listOf(posting(accountId, BigDecimal.fromInt(50))))
        assertFalse(entry.isEconomicEvent)
    }

    // -------------------------------------------------------------------------
    // Posting cardinality invariants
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
    fun `transfer entry with exactly 2 postings is valid`() {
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
    fun `transfer entry with 1 posting throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(EntryType.TRANSFER, listOf(posting(accountId, BigDecimal.fromInt(-500))))
        }
    }

    @Test
    fun `transfer entry with 3 postings throws`() {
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
    // categoryId constraints: transfer/adjustment must not have a category
    // -------------------------------------------------------------------------

    @Test
    fun `transfer with categoryId throws`() {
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
    fun `adjustment with categoryId throws`() {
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
    // v2-readiness fields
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
    // split transaction invariants
    // -------------------------------------------------------------------------

    @Test
    fun `pre-existing single-category entry with empty allocations remains valid`() {
        val entry = buildEntry(
            EntryType.EXPENSE,
            listOf(posting(accountId, BigDecimal.fromInt(-100))),
            categoryId = "cat-food",
        )
        assertEquals("cat-food", entry.categoryId)
        assertTrue(entry.categoryAllocations.isEmpty())
    }

    @Test
    fun `split expense entry with null categoryId and 2 allocations is valid`() {
        val entry = buildEntry(
            EntryType.EXPENSE,
            listOf(posting(accountId, BigDecimal.fromInt(-100))),
            categoryId = null,
            categoryAllocations = listOf(
                allocation("cat-groceries", BigDecimal.fromInt(60)),
                allocation("cat-household", BigDecimal.fromInt(40)),
            ),
        )
        assertEquals(2, entry.categoryAllocations.size)
    }

    @Test
    fun `both categoryId and categoryAllocations populated throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.EXPENSE,
                listOf(posting(accountId, BigDecimal.fromInt(-100))),
                categoryId = "cat-food",
                categoryAllocations = listOf(
                    allocation("cat-groceries", BigDecimal.fromInt(60)),
                    allocation("cat-household", BigDecimal.fromInt(40)),
                ),
            )
        }
    }

    @Test
    fun `a single category allocation throws (split requires at least 2)`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.EXPENSE,
                listOf(posting(accountId, BigDecimal.fromInt(-100))),
                categoryId = null,
                categoryAllocations = listOf(allocation("cat-groceries", BigDecimal.fromInt(100))),
            )
        }
    }

    @Test
    fun `split allocations summing to less than the posting amount throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.EXPENSE,
                listOf(posting(accountId, BigDecimal.fromInt(-100))),
                categoryId = null,
                categoryAllocations = listOf(
                    allocation("cat-groceries", BigDecimal.fromInt(60)),
                    allocation("cat-household", BigDecimal.fromInt(30)),
                ),
            )
        }
    }

    @Test
    fun `split allocation in a different currency than the posting throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.EXPENSE,
                listOf(posting(accountId, BigDecimal.fromInt(-100))),
                categoryId = null,
                categoryAllocations = listOf(
                    allocation("cat-groceries", BigDecimal.fromInt(60)),
                    allocation("cat-household", BigDecimal.fromInt(40), currency = ves),
                ),
            )
        }
    }

    @Test
    fun `transfer with categoryAllocations throws`() {
        assertFailsWith<IllegalArgumentException> {
            buildEntry(
                EntryType.TRANSFER,
                listOf(
                    posting(accountId, BigDecimal.fromInt(-200)),
                    posting(accountId2, BigDecimal.fromInt(200)),
                ),
                categoryId = null,
                categoryAllocations = listOf(
                    allocation("cat-a", BigDecimal.fromInt(100)),
                    allocation("cat-b", BigDecimal.fromInt(100)),
                ),
            )
        }
    }

    @Test
    fun `split income entry emits allocations matching the posting amount`() {
        val entry = buildEntry(
            EntryType.INCOME,
            listOf(posting(accountId, BigDecimal.fromInt(100))),
            categoryId = null,
            categoryAllocations = listOf(
                allocation("cat-salary", BigDecimal.fromInt(70)),
                allocation("cat-bonus", BigDecimal.fromInt(30)),
            ),
        )
        assertEquals(2, entry.categoryAllocations.size)
    }

    // -------------------------------------------------------------------------
    // Tags
    // -------------------------------------------------------------------------

    @Test
    fun `entry has no tags by default`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        assertTrue(entry.tags.isEmpty())
    }

    @Test
    fun `withTag adds a tag`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        val tagged = entry.withTag("vacation")
        assertEquals(listOf("vacation"), tagged.tags)
    }

    @Test
    fun `withTag is idempotent and does not duplicate an existing tag`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        val tagged = entry.withTag("vacation").withTag("vacation")
        assertEquals(listOf("vacation"), tagged.tags)
    }

    @Test
    fun `withTag rejects an empty tag`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        assertFailsWith<IllegalArgumentException> {
            entry.withTag("")
        }
    }

    @Test
    fun `withTag rejects a whitespace-only tag`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        assertFailsWith<IllegalArgumentException> {
            entry.withTag("   ")
        }
    }

    @Test
    fun `withTag exact-matches case-sensitively`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        val tagged = entry.withTag("Vacation").withTag("vacation")
        assertEquals(listOf("Vacation", "vacation"), tagged.tags)
    }

    @Test
    fun `withoutTag removes all exact matches`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
            .withTag("vacation")
        val untagged = entry.withoutTag("vacation")
        assertTrue(untagged.tags.isEmpty())
    }

    @Test
    fun `withoutTag on an absent tag is a no-op`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
            .withTag("vacation")
        val stillTagged = entry.withoutTag("gift")
        assertEquals(listOf("vacation"), stillTagged.tags)
    }

    @Test
    fun `hasTag reports exact case-sensitive containment`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
            .withTag("vacation")
        assertTrue(entry.hasTag("vacation"))
        assertFalse(entry.hasTag("gift"))
        assertFalse(entry.hasTag("Vacation"))
    }

    @Test
    fun `tag CRUD round-trip via double-add, contains-filter and removal`() {
        val entry = buildEntry(EntryType.INCOME, listOf(posting(accountId, BigDecimal.fromInt(100))))
        val tagged = entry.withTag("vacation").withTag("vacation")
        assertEquals(listOf("vacation"), tagged.tags)

        val entries = listOf(tagged)
        assertEquals(listOf(tagged), entries.filter { it.hasTag("vacation") })
        assertTrue(entries.filter { it.hasTag("gift") }.isEmpty())

        val untagged = tagged.withoutTag("vacation")
        assertFalse(untagged.hasTag("vacation"))
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun allocation(categoryId: String, amount: BigDecimal, currency: CurrencyCode = usd) = CategoryAllocation(
        categoryId = categoryId,
        amount = Money(amount, currency),
    )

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
        categoryAllocations: List<CategoryAllocation> = emptyList(),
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
        categoryAllocations = categoryAllocations,
    )
}
