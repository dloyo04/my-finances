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
     * Generates one [GeneratedRecurrence] per template in [dueTemplates].
     *
     * Per template, every scheduled date between its current position and [asOf] is
     * computed ([dueDatesUntil]) — there can be more than one if the template went
     * unprocessed for several periods (e.g. the app wasn't opened for a few days). Only the
     * LATEST of those dates is materialized as a [com.myfinances.ledger.domain.LedgerEntry]
     * (never more than one entry per template per call); every earlier date in that same
     * gap is recorded as [GeneratedRecurrence.missedOccurrences] with
     * [RecurringOccurrenceStatus.MISSED] instead of being silently skipped over, so the user
     * keeps visibility into charges the app didn't track while it wasn't running.
     *
     * [idFactory] mints ids for the new [RecurringOccurrence], each MISSED occurrence, and
     * the generated [com.myfinances.ledger.domain.LedgerEntry] / posting.
     */
    fun generateBatch(
        dueTemplates: List<RecurringTemplate>,
        asOf: LocalDate,
        occurredAt: Instant,
        idFactory: () -> String,
    ): List<GeneratedRecurrence> = dueTemplates.map { template ->
        val dueDates = dueDatesUntil(template, asOf)
        val scheduledDate = dueDates.last()
        val missedOccurrences = dueDates.dropLast(1).map { missedDate ->
            RecurringOccurrence(
                id = idFactory(),
                templateId = template.id,
                scheduledDate = missedDate,
                status = RecurringOccurrenceStatus.MISSED,
            )
        }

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

        GeneratedRecurrence(
            occurrence = generatedOccurrence,
            entry = entry,
            updatedTemplate = updatedTemplate,
            missedOccurrences = missedOccurrences,
        )
    }

    /**
     * Every scheduled date for [template], in chronological order, strictly after its
     * current position (i.e. every result of repeatedly applying [advance]) up to and
     * including [asOf]. Always returns at least one date — callers only reach this once
     * [getDueOccurrences] / [calculateNextOccurrence] already confirmed the template is due.
     *
     * Bounded by [asOf], so this never loops unboundedly regardless of how long a template
     * has gone unprocessed.
     */
    private fun dueDatesUntil(template: RecurringTemplate, asOf: LocalDate): List<LocalDate> {
        val dates = mutableListOf<LocalDate>()
        var next = calculateNextOccurrence(template)
        while (next <= asOf) {
            dates += next
            next = advance(next, template.frequency)
        }
        return dates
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
