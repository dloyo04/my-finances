package com.myfinances.recurring.domain

/**
 * Lifecycle state of a single [RecurringOccurrence].
 *
 * - [PENDING]: scheduled but not yet processed.
 * - [GENERATED]: a [com.myfinances.ledger.domain.LedgerEntry] was created for it.
 * - [SKIPPED]: deliberately omitted (see [RecurringOccurrence.skip]); no entry generated.
 * - [MISSED]: a scheduled occurrence that fell inside a processing gap (the app/job did not
 *   run for a while) and was superseded by a later, more recent due date for the same
 *   template. Assigned by [RecurringScheduleService.generateBatch]: when a template is
 *   behind schedule by more than one period, only the latest due date is materialized as a
 *   [GENERATED] ledger entry; every earlier due-but-unprocessed date in that gap is recorded
 *   as MISSED instead of being silently dropped, so the user can see what was missed.
 */
enum class RecurringOccurrenceStatus {
    PENDING,
    GENERATED,
    SKIPPED,
    MISSED,
}
