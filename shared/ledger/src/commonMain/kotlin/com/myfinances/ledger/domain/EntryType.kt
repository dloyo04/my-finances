package com.myfinances.ledger.domain

/**
 * Discriminates the type of a [LedgerEntry].
 *
 * - INCOME / EXPENSE: economic events; [LedgerEntry.isEconomicEvent] = true.
 * - TRANSFER / ADJUSTMENT: non-economic; [LedgerEntry.isEconomicEvent] = false (R3, R4).
 */
enum class EntryType {
    INCOME,
    EXPENSE,
    TRANSFER,
    ADJUSTMENT,
}
