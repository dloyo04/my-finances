package com.myfinances.reporting.domain

/**
 * Result of [CashFlowService.getCashFlow]/[CashFlowService.bucket]: the bucketed [entries]
 * plus [skippedPostingIds] — postings that could not be converted into the reporting currency
 * (no exchange rate quote available for that pair/date) and were therefore excluded from every
 * bucket they would otherwise have contributed to, including the derived opening balance.
 *
 * [skippedPostingIds] makes partial conversion explicit to the caller instead of silently
 * under-reporting cash flow.
 */
data class CashFlowReport(
    val entries: List<CashFlowEntry>,
    val skippedPostingIds: List<String> = emptyList(),
)
