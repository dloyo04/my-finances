package com.myfinances.reporting.domain

import com.myfinances.money.Money

/**
 * A single account's derived balance, as surfaced on the dashboard.
 */
data class AccountBalance(
    val accountId: String,
    val accountName: String,
    val balance: Money,
)
