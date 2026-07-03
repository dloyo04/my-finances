package com.myfinances.recurring.domain

/**
 * Lifecycle state of a single [RecurringOccurrence].
 *
 * - [PENDING]: scheduled but not yet processed.
 * - [GENERATED]: a [com.myfinances.ledger.domain.LedgerEntry] was created for it.
 * - [SKIPPED]: deliberately omitted (see [RecurringOccurrence.skip]); no entry generated.
 * - [MISSED]: a scheduled occurrence that was never processed in time (oversight signal).
 */
enum class RecurringOccurrenceStatus {
    PENDING,
    GENERATED,
    SKIPPED,
    MISSED,
}
