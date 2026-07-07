package com.myfinances.recurring.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecurringScheduleServiceTest {

    private val service = RecurringScheduleService()
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    private fun template(
        frequency: RecurringFrequency,
        startDate: LocalDate,
        lastOccurrence: LocalDate? = null,
        status: RecurringTemplateStatus = RecurringTemplateStatus.ACTIVE,
    ) = RecurringTemplate(
        id = "tpl-1",
        name = "Netflix",
        amount = Money(BigDecimal.TEN, CurrencyCode("USD")),
        sourceId = "acc-1",
        startDate = startDate,
        frequency = frequency,
        lastOccurrence = lastOccurrence,
        status = status,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `calculateNextOccurrence with no lastOccurrence returns startDate`() {
        val tpl = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 3, 15))

        assertEquals(LocalDate(2026, 3, 15), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `calculateNextOccurrence for DAILY advances by one day`() {
        val tpl = template(RecurringFrequency.DAILY, startDate = LocalDate(2026, 1, 1), lastOccurrence = LocalDate(2026, 1, 5))

        assertEquals(LocalDate(2026, 1, 6), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `calculateNextOccurrence for WEEKLY advances by seven days`() {
        val tpl = template(RecurringFrequency.WEEKLY, startDate = LocalDate(2026, 1, 1), lastOccurrence = LocalDate(2026, 1, 5))

        assertEquals(LocalDate(2026, 1, 12), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `calculateNextOccurrence for MONTHLY on the 31st rolls to the last day of a 30-day month`() {
        val tpl = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 1, 31), lastOccurrence = LocalDate(2026, 1, 31))

        // April has 30 days; the naive "same day next month" would overflow to May 1.
        assertEquals(LocalDate(2026, 4, 30), service.calculateNextOccurrence(tpl.copy(lastOccurrence = LocalDate(2026, 3, 31))))
    }

    @Test
    fun `calculateNextOccurrence for MONTHLY on the 31st rolls to Feb 28 in a non-leap year`() {
        val tpl = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 1, 31), lastOccurrence = LocalDate(2026, 1, 31))

        assertEquals(LocalDate(2026, 2, 28), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `calculateNextOccurrence for ANNUAL on Feb 29 rolls to Feb 28 in a non-leap year`() {
        val tpl = template(RecurringFrequency.ANNUAL, startDate = LocalDate(2024, 2, 29), lastOccurrence = LocalDate(2024, 2, 29))

        assertEquals(LocalDate(2025, 2, 28), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `getDueOccurrences returns only ACTIVE templates whose next occurrence is on or before asOf`() {
        val due = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 1, 1))
        val notYetDue = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 6, 1)).copy(id = "tpl-2")
        val pausedButDue = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 1, 1), status = RecurringTemplateStatus.PAUSED)
            .copy(id = "tpl-3")

        val result = service.getDueOccurrences(listOf(due, notYetDue, pausedButDue), asOf = LocalDate(2026, 1, 15))

        assertEquals(listOf("tpl-1"), result.map { it.id })
    }

    @Test
    fun `getDueOccurrences excludes templates whose next occurrence is after asOf`() {
        val tpl = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 3, 1))

        val result = service.getDueOccurrences(listOf(tpl), asOf = LocalDate(2026, 1, 15))

        assertTrue(result.isEmpty())
    }

    @Test
    fun `generateBatch produces one GeneratedRecurrence per due template with a marked-GENERATED occurrence`() {
        val tpl = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 1, 1))

        val results = service.generateBatch(
            dueTemplates = listOf(tpl),
            asOf = LocalDate(2026, 1, 15),
            occurredAt = now,
            idFactory = { "generated-id" },
        )

        assertEquals(1, results.size)
        val result = results.single()
        assertEquals(RecurringOccurrenceStatus.GENERATED, result.occurrence.status)
        assertEquals(result.entry.id, result.occurrence.generatedEntryId)
        assertEquals(LocalDate(2026, 1, 1), result.updatedTemplate.lastOccurrence)
    }

    @Test
    fun `calculateNextOccurrence for BIWEEKLY advances by fourteen days`() {
        val tpl = template(RecurringFrequency.BIWEEKLY, startDate = LocalDate(2026, 1, 1), lastOccurrence = LocalDate(2026, 1, 15))
        assertEquals(LocalDate(2026, 1, 29), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `calculateNextOccurrence for QUARTERLY advances by three months with end-of-month safety`() {
        val tpl = template(RecurringFrequency.QUARTERLY, startDate = LocalDate(2026, 1, 31), lastOccurrence = LocalDate(2026, 1, 31))
        assertEquals(LocalDate(2026, 4, 30), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `calculateNextOccurrence for SEMIANNUAL advances by six months`() {
        val tpl = template(RecurringFrequency.SEMIANNUAL, startDate = LocalDate(2026, 1, 1), lastOccurrence = LocalDate(2026, 1, 1))
        assertEquals(LocalDate(2026, 7, 1), service.calculateNextOccurrence(tpl))
    }

    @Test
    fun `generateBatch for a template last processed 5 days ago generates only today's occurrence and records the gap as MISSED`() {
        val tpl = template(RecurringFrequency.DAILY, startDate = LocalDate(2026, 1, 1), lastOccurrence = LocalDate(2026, 1, 10))

        val results = service.generateBatch(
            dueTemplates = listOf(tpl),
            asOf = LocalDate(2026, 1, 15),
            occurredAt = now,
            idFactory = { "id" },
        )

        assertEquals(1, results.size)
        val result = results.single()
        assertEquals(RecurringOccurrenceStatus.GENERATED, result.occurrence.status)
        assertEquals(LocalDate(2026, 1, 15), result.occurrence.scheduledDate)
        assertEquals(LocalDate(2026, 1, 15), result.updatedTemplate.lastOccurrence)

        assertEquals(4, result.missedOccurrences.size)
        assertEquals(
            listOf(LocalDate(2026, 1, 11), LocalDate(2026, 1, 12), LocalDate(2026, 1, 13), LocalDate(2026, 1, 14)),
            result.missedOccurrences.map { it.scheduledDate },
        )
        assertTrue(result.missedOccurrences.all { it.status == RecurringOccurrenceStatus.MISSED })
    }

    @Test
    fun `generateBatch for a WEEKLY template behind by several periods records only the earlier gap dates as MISSED`() {
        val tpl = template(RecurringFrequency.WEEKLY, startDate = LocalDate(2026, 1, 1), lastOccurrence = LocalDate(2026, 1, 1))

        val results = service.generateBatch(
            dueTemplates = listOf(tpl),
            asOf = LocalDate(2026, 1, 29),
            occurredAt = now,
            idFactory = { "id" },
        )

        val result = results.single()
        // Due dates in the gap: Jan 8, 15, 22, 29 - only the latest (29th) is GENERATED.
        assertEquals(LocalDate(2026, 1, 29), result.occurrence.scheduledDate)
        assertEquals(
            listOf(LocalDate(2026, 1, 8), LocalDate(2026, 1, 15), LocalDate(2026, 1, 22)),
            result.missedOccurrences.map { it.scheduledDate },
        )
    }

    @Test
    fun `generateBatch for a template exactly on schedule produces no MISSED occurrences`() {
        val tpl = template(RecurringFrequency.MONTHLY, startDate = LocalDate(2026, 1, 1))

        val results = service.generateBatch(
            dueTemplates = listOf(tpl),
            asOf = LocalDate(2026, 1, 15),
            occurredAt = now,
            idFactory = { "id" },
        )

        assertTrue(results.single().missedOccurrences.isEmpty())
    }

    @Test
    fun `generateBatch with endDate marks template COMPLETED when next occurrence exceeds endDate`() {
        val tpl = template(RecurringFrequency.WEEKLY, startDate = LocalDate(2026, 1, 1)).copy(
            endDate = LocalDate(2026, 1, 5)
        )

        val results = service.generateBatch(
            dueTemplates = listOf(tpl),
            asOf = LocalDate(2026, 1, 15),
            occurredAt = now,
            idFactory = { "id" },
        )

        assertEquals(1, results.size)
        val result = results.single()
        assertEquals(RecurringTemplateStatus.COMPLETED, result.updatedTemplate.status)
        assertNull(result.updatedTemplate.nextOccurrence)
    }
}
