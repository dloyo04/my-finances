package com.myfinances.ledger.domain

/**
 * Pairs a [Posting] with the archived state of its parent [LedgerEntry].
 *
 * Used by [BalanceService] to filter out postings whose parent entry has
 * been soft-deleted (archivedAt != null), as required by R2 and R-ACC-08.
 */
data class PostingWithArchiveFlag(
    val posting: Posting,
    val entryIsArchived: Boolean,
)
