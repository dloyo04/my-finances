package com.nomoney.recurring.domain

import com.nomoney.ledger.domain.LedgerEntry

/**
 * Output of [RecurringScheduleService.generateBatch] for a single due template: the
 * [LedgerEntry] to persist, the [occurrence] that produced it (already marked
 * [RecurringOccurrenceStatus.GENERATED]), the [updatedTemplate] with its
 * [RecurringTemplate.lastOccurrence] / [RecurringTemplate.nextOccurrence] /
 * [RecurringTemplate.status] advanced, and any [missedOccurrences] — earlier due dates in the
 * same processing gap that were superseded by [occurrence] and are recorded as
 * [RecurringOccurrenceStatus.MISSED] rather than silently dropped.
 *
 * All values are plain — callers ([com.nomoney.recurring.usecase.ProcessDueRecurringTemplatesUseCase])
 * are responsible for persisting them.
 */
data class GeneratedRecurrence(
    val occurrence: RecurringOccurrence,
    val entry: LedgerEntry,
    val updatedTemplate: RecurringTemplate,
    val missedOccurrences: List<RecurringOccurrence> = emptyList(),
)
