package com.nomoney.reporting.domain

/**
 * Bucketing granularity for [CashFlowService.getCashFlow].
 */
enum class CashFlowInterval {
    DAILY,
    WEEKLY,
    MONTHLY,
}
