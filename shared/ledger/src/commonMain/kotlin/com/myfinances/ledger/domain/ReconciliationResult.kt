package com.myfinances.ledger.domain

import com.myfinances.money.Money

/**
 * Result of [ReconciliationService.reconcile].
 *
 * - [NoAdjustmentNeeded]: drift is zero; no action required (REC-S1).
 * - [AdjustmentEntry]: drift is non-zero; contains the ready-to-persist
 *   [LedgerEntry] + [Posting] pair. The CALLER persists them (R6).
 */
sealed class ReconciliationResult {

    /** The derived balance already matches the real balance. */
    data object NoAdjustmentNeeded : ReconciliationResult()

    /**
     * An adjustment entry must be persisted to bring the account into balance.
     *
     * @param drift    The signed drift: realBalance − derivedBalance.
     *                 Positive = account had more money than recorded.
     *                 Negative = account had less money than recorded.
     * @param entry    The [LedgerEntry] to persist (type=ADJUSTMENT, no category,
     *                 isEconomicEvent=false, sourceOfEntry=ADJUSTMENT).
     * @param posting  The [Posting] to persist alongside [entry].
     */
    data class AdjustmentEntry(
        val drift: Money,
        val entry: LedgerEntry,
        val posting: Posting,
    ) : ReconciliationResult()
}
