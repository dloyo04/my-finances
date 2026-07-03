package com.myfinances.recurring.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Pure, stateless date-math and batch-generation service for [RecurringTemplate]s.
 *
 * Operates entirely on caller-provided data (no I/O, no repository access), mirroring
 * `ExchangeRateService`'s pattern: business logic stays trivially unit-testable, and
 * orchestration (fetching templates, persisting results) is the use case's job.
 *
 * Month-based frequencies are end-of-month safe: advancing "Jan 31" by one month lands on
 * "Feb 28" (or 29 in a leap year), never overflowing into March.
 */
class RecurringScheduleService {

    /**
     * The next date this [template] is due, given its [RecurringTemplate.lastOccurrence].
     *
     * If the template has never been processed ([RecurringTemplate.lastOccurrence] is
     * null), the next occurrence IS [RecurringTemplate.startDate] itself (the first run).
     * Otherwise it is [RecurringTemplate.lastOccurrence] advanced by one [RecurringTemplate.frequency] step.
     */
    fun calculateNextOccurrence(template: RecurringTemplate): LocalDate {
        val base = template.lastOccurrence ?: return template.startDate
        return advance(base, template.frequency)
    }

    /**
     * Filters [templates] down to those that are [RecurringTemplateStatus.ACTIVE] and
     * whose [calculateNextOccurrence] falls on or before [asOf].
     */
    fun getDueOccurrences(templates: List<RecurringTemplate>, asOf: LocalDate): List<RecurringTemplate> =
        templates.filter { template ->
            template.status == RecurringTemplateStatus.ACTIVE && calculateNextOccurrence(template) <= asOf
        }

    /**
     * Generates one [GeneratedRecurrence] per template in [dueTemplates] — the occurrence
     * due on or before [asOf].
     *
     * Only the single most-overdue occurrence per template is generated per call (no
     * catch-up loop over every missed date); a template far behind schedule catches up
     * one step per processing run, which also rules out any unbounded date-math loop.
     *
     * [idFactory] mints ids for both the new [RecurringOccurrence] and its generated
     * [com.myfinances.ledger.domain.LedgerEntry] / posting — called 3 times per due template.
     */
    fun generateBatch(
        dueTemplates: List<RecurringTemplate>,
        asOf: LocalDate,
        occurredAt: Instant,
        idFactory: () -> String,
    ): List<GeneratedRecurrence> = dueTemplates.map { template ->
        val scheduledDate = calculateNextOccurrence(template)
        val occurrence = RecurringOccurrence(
            id = idFactory(),
            templateId = template.id,
            scheduledDate = scheduledDate,
        )
        val entry = occurrence.generate(
            template = template,
            ledgerEntryId = idFactory(),
            postingId = idFactory(),
            occurredAt = occurredAt,
        )
        val generatedOccurrence = occurrence.copy(
            status = RecurringOccurrenceStatus.GENERATED,
            generatedEntryId = entry.id,
        )
        val updatedTemplate = advanceTemplate(template, scheduledDate)

        GeneratedRecurrence(occurrence = generatedOccurrence, entry = entry, updatedTemplate = updatedTemplate)
    }

    /**
     * Returns [template] with [RecurringTemplate.lastOccurrence] set to [processedDate] and
     * [RecurringTemplate.nextOccurrence] recalculated from it; flips [RecurringTemplate.status]
     * to [RecurringTemplateStatus.COMPLETED] once the recalculated next run would fall
     * after [RecurringTemplate.endDate].
     */
    private fun advanceTemplate(template: RecurringTemplate, processedDate: LocalDate): RecurringTemplate {
        val advanced = template.copy(lastOccurrence = processedDate)
        val next = calculateNextOccurrence(advanced)
        val endDate = template.endDate
        val isCompleted = endDate != null && next > endDate
        return advanced.copy(
            nextOccurrence = if (isCompleted) null else next,
            status = if (isCompleted) RecurringTemplateStatus.COMPLETED else template.status,
        )
    }

    private fun advance(date: LocalDate, frequency: RecurringFrequency): LocalDate = when (frequency) {
        RecurringFrequency.DAILY -> date.plus(DatePeriod(days = 1))
        RecurringFrequency.WEEKLY -> date.plus(DatePeriod(days = 7))
        RecurringFrequency.BIWEEKLY -> date.plus(DatePeriod(days = 14))
        RecurringFrequency.MONTHLY -> addMonthsSafe(date, 1)
        RecurringFrequency.QUARTERLY -> addMonthsSafe(date, 3)
        RecurringFrequency.SEMIANNUAL -> addMonthsSafe(date, 6)
        RecurringFrequency.ANNUAL -> addMonthsSafe(date, 12)
    }

    /**
     * Adds [months] to [date], clamping the day-of-month to the target month's actual
     * length (e.g. Jan 31 + 1 month = Feb 28/29, never "Mar 3").
     */
    private fun addMonthsSafe(date: LocalDate, months: Int): LocalDate {
        val totalMonths = (date.monthNumber - 1) + months
        val year = date.year + totalMonths.floorDiv(12)
        val month = totalMonths.mod(12) + 1
        val day = minOf(date.dayOfMonth, lastDayOfMonth(year, month))
        return LocalDate(year, month, day)
    }

    private fun lastDayOfMonth(year: Int, month: Int): Int {
        val firstOfNextMonth = if (month == 12) LocalDate(year + 1, 1, 1) else LocalDate(year, month + 1, 1)
        return firstOfNextMonth.minus(DatePeriod(days = 1)).dayOfMonth
    }
}
