package com.myfinances.ledger.domain

/**
 * Provenance of a [LedgerEntry] — how it was created (R-V2-01).
 *
 * In v1 all entries are [MANUAL].
 * Other values are reserved for v2 workflows.
 */
enum class SourceOfEntry {
    MANUAL,
    RECURRING,
    IMPORT,
    ADJUSTMENT,
    AGENT,
}
