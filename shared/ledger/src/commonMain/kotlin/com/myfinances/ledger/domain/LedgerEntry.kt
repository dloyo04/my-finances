package com.myfinances.ledger.domain

import kotlinx.datetime.Instant

/**
 * The unified economic record — income, expense, transfer, or adjustment (ADR-1).
 *
 * Invariants:
 *  - INCOME / EXPENSE / ADJUSTMENT: exactly 1 [Posting] (R-TXN-06).
 *  - TRANSFER: exactly 2 [Posting]s (R-TXN-06).
 *  - TRANSFER / ADJUSTMENT: [categoryId] must be null (R-TXN-07).
 *
 * Derived:
 *  - [isEconomicEvent]: true for INCOME / EXPENSE; false for TRANSFER / ADJUSTMENT (R3, R4).
 *
 * v2-readiness fields (R-V2-01):
 *  - [externalId]: nullable string; set by bank-sync in v2.
 *  - [reconciliationStatus]: defaults to [ReconciliationStatus.UNRECONCILED].
 *  - [sourceOfEntry]: defaults to [SourceOfEntry.MANUAL].
 *  - [recurringOccurrenceId]: set when materialized from a recurring template.
 */
data class LedgerEntry(
    val id: String,
    val entryType: EntryType,
    val postings: List<Posting>,
    val occurredAt: Instant,
    val recordedAt: Instant,
    val payee: String? = null,
    val note: String? = null,
    val categoryId: String? = null,
    val incomeSourceId: String? = null,
    // v2-readiness fields (R-V2-01)
    val externalId: String? = null,
    val reconciliationStatus: ReconciliationStatus = ReconciliationStatus.UNRECONCILED,
    val sourceOfEntry: SourceOfEntry = SourceOfEntry.MANUAL,
    val recurringOccurrenceId: String? = null,
    val archivedAt: Instant? = null,
) {
    init {
        // Posting cardinality (R-TXN-06)
        when (entryType) {
            EntryType.TRANSFER -> require(postings.size == 2) {
                "Transfer must have exactly 2 postings, got ${postings.size}"
            }
            EntryType.INCOME,
            EntryType.EXPENSE,
            EntryType.ADJUSTMENT -> require(postings.size == 1) {
                "${entryType.name} must have exactly 1 posting, got ${postings.size}"
            }
        }

        // Category constraint (R-TXN-07)
        if (entryType == EntryType.TRANSFER || entryType == EntryType.ADJUSTMENT) {
            require(categoryId == null) {
                "${entryType.name} must not have a categoryId, got '$categoryId'"
            }
        }
    }

    /**
     * True for INCOME and EXPENSE; false for TRANSFER and ADJUSTMENT (R3, R4).
     * Excludes this entry from P&L reporting when false.
     */
    val isEconomicEvent: Boolean
        get() = entryType == EntryType.INCOME || entryType == EntryType.EXPENSE
}
