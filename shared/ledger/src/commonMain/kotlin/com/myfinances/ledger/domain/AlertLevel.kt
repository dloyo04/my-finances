package com.myfinances.ledger.domain

/**
 * Balance-alert severity produced by [BalanceAlertService.classify] for an account
 * that has alerting enabled and a configured [Account.minimumBalance].
 */
enum class AlertLevel {
    OK,
    WARNING,
    CRITICAL,
}
