package com.myfinances.recurring.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.SourceOfEntry
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RecurringOccurrenceTest {

    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun expenseTemplate() = RecurringTemplate(
        id = "tpl-1",
        name = "Netflix",
        amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
        sourceId = "acc-1",
        startDate = LocalDate(2026, 1, 1),
        frequency = RecurringFrequency.MONTHLY,
        createdAt = now,
        updatedAt = now,
    )

    private fun incomeTemplate() = RecurringTemplate(
        id = "tpl-2",
        name = "Salary",
        amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
        destinationId = "acc-2",
        startDate = LocalDate(2026, 1, 1),
        frequency = RecurringFrequency.MONTHLY,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `generate builds an EXPENSE entry with a negative posting on sourceId`() {
        val occurrence = RecurringOccurrence(
            id = "occ-1",
            templateId = "tpl-1",
            scheduledDate = LocalDate(2026, 1, 1),
        )

        val entry = occurrence.generate(
            template = expenseTemplate(),
            ledgerEntryId = "entry-1",
            postingId = "post-1",
            occurredAt = now,
        )

        assertEquals(EntryType.EXPENSE, entry.entryType)
        assertEquals(1, entry.postings.size)
        assertEquals("acc-1", entry.postings.single().accountId)
        assertEquals(BigDecimal.TEN.negate(), entry.postings.single().amount)
        assertEquals(SourceOfEntry.RECURRING, entry.sourceOfEntry)
        assertEquals("occ-1", entry.recurringOccurrenceId)
    }

    @Test
    fun `generate builds an INCOME entry with a positive posting on destinationId`() {
        val occurrence = RecurringOccurrence(
            id = "occ-2",
            templateId = "tpl-2",
            scheduledDate = LocalDate(2026, 1, 1),
        )

        val entry = occurrence.generate(
            template = incomeTemplate(),
            ledgerEntryId = "entry-2",
            postingId = "post-2",
            occurredAt = now,
        )

        assertEquals(EntryType.INCOME, entry.entryType)
        assertEquals("acc-2", entry.postings.single().accountId)
        assertEquals(BigDecimal.TEN, entry.postings.single().amount)
    }

    @Test
    fun `skip marks the occurrence SKIPPED and keeps the reason as notes`() {
        val occurrence = RecurringOccurrence(
            id = "occ-1",
            templateId = "tpl-1",
            scheduledDate = LocalDate(2026, 1, 1),
        )

        val skipped = occurrence.skip("insufficient funds")

        assertEquals(RecurringOccurrenceStatus.SKIPPED, skipped.status)
        assertEquals("insufficient funds", skipped.notes)
     }

    @Test
    fun `generate with mismatched templateId throws IllegalArgumentException`() {
        val occurrence = RecurringOccurrence(
            id = "occ-1",
            templateId = "tpl-1",
            scheduledDate = LocalDate(2026, 1, 1),
        )

        assertFailsWith<IllegalArgumentException> {
            occurrence.generate(
                template = expenseTemplate().copy(id = "tpl-mismatch"),
                ledgerEntryId = "entry-1",
                postingId = "post-1",
                occurredAt = now,
            )
        }
    }
}
