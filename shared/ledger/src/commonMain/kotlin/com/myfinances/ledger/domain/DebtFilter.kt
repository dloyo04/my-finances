package com.myfinances.ledger.domain

/**
 * Debt Mode filter mode shared by reporting computations (net worth, P&L) to decide whether
 * debt-marked entries participate. Lives in `:shared:ledger` (not `:shared:reporting`) so
 * ledger never has to import reporting; reporting already depends on ledger and imports this
 * enum instead.
 *
 * An entry with [LedgerEntry.debtInfo] `== null` is treated as "not debt" — included under
 * [EXCLUDE_DEBT] and [ALL], excluded only under [ONLY_DEBT] (see [matchesDebtFilter]) — so
 * historical entries with no debt marking are never silently dropped by the default.
 */
enum class DebtFilter {
    /** Debt-marked entries are excluded. This is the default for reporting computations. */
    EXCLUDE_DEBT,

    /** Only debt-marked entries are included. */
    ONLY_DEBT,

    /** Every entry is included regardless of debt marking. */
    ALL,
}

/** True when this entry should be included in a computation under [mode]. */
fun LedgerEntry.matchesDebtFilter(mode: DebtFilter): Boolean = when (mode) {
    DebtFilter.EXCLUDE_DEBT -> debtInfo == null
    DebtFilter.ONLY_DEBT -> debtInfo != null
    DebtFilter.ALL -> true
}
