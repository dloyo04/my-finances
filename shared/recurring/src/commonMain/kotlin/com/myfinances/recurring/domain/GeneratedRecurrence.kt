package com.myfinances.recurring.domain

import com.myfinances.ledger.domain.LedgerEntry

/**
 * Output of [RecurringScheduleService.generateBatch] for a single due template: the
 * [LedgerEntry] to persist, the [occurrence] that produced it (already marked
 * [RecurringOccurrenceStatus.GENERATED]), and the [updatedTemplate] with its
 * [RecurringTemplate.lastOccurrence] / [RecurringTemplate.nextOccurrence] /
 * [RecurringTemplate.status] advanced.
 *
 * All three are plain values — callers ([com.myfinances.recurring.usecase.ProcessDueRecurringTemplatesUseCase])
 * are responsible for persisting them atomically.
 */
data class GeneratedRecurrence(
    val occurrence: RecurringOccurrence,
    val entry: LedgerEntry,
    val updatedTemplate: RecurringTemplate,
)
