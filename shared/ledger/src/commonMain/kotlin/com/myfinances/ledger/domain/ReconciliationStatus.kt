package com.myfinances.ledger.domain

/**
 * Reconciliation status of a [LedgerEntry] (R-TXN-07, R-V2-01).
 *
 * In v1 all entries default to [UNRECONCILED].
 * [RECONCILED] and [LOCKED] are reserved for v2 bank-sync workflows.
 */
enum class ReconciliationStatus {
    UNRECONCILED,
    RECONCILED,
    LOCKED,
}
