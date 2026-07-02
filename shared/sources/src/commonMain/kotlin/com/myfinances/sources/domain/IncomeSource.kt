package com.myfinances.sources.domain

import kotlinx.datetime.Instant

/**
 * A dimension/tag applied to ledger entries to attribute income to its origin
 * (e.g. a job, a client, a side project).
 *
 * An [IncomeSource] carries NO money and NO hierarchy — it is a flat classification only.
 * [isSeparateContext] toggles a presentation/aggregation behavior in the UI (whether this
 * source also gets its own isolated balance + P&L lens on top of the common pool); it never
 * moves money, creates accounts, or creates postings. Actual balance/P&L computation for
 * separate-context sources is a Reporting-module concern, not owned here.
 *
 * Invariants:
 *  - [name] must be non-blank.
 */
data class IncomeSource(
    val id: String,
    val name: String,
    val isSeparateContext: Boolean = false,
    val sortOrder: Int = 0,
    val icon: String? = null,
    val color: String? = null,
    val archivedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "IncomeSource name must not be blank" }
    }
}
