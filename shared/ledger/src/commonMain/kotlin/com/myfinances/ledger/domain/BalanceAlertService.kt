package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money

/**
 * Pure domain service: classifies an account's current balance against its own
 * configured minimum-balance threshold and warning ratio.
 *
 * This service is stateless and has NO I/O; it does not compute the balance itself —
 * the caller supplies an already-derived [Money] value (e.g. from [BalanceService]).
 *
 * This is a domain API with no caller yet — it is awaiting the future balance-alert UI
 * layer (notifications/badges) that will invoke [classify] per account.
 */
class BalanceAlertService {

    /**
     * Classifies [currentBalance] against [account]'s own alert configuration.
     *
     * Returns `null` when [Account.alertEnabled] is `false` or [Account.minimumBalance]
     * is unset — no alert applies regardless of balance. Otherwise returns `CRITICAL`
     * when the balance is below the minimum, `WARNING` when it is at or above the
     * minimum but at or below `minimumBalance * account.warningThresholdRatio`, and
     * `OK` above that ceiling.
     *
     * No currency conversion is performed; [currentBalance] is assumed to already be
     * in the account's own currency, consistent with [Account.minimumBalance]'s
     * same-currency invariant.
     */
    fun classify(account: Account, currentBalance: Money): AlertLevel? {
        val minimumBalance = account.minimumBalance
        if (!account.alertEnabled || minimumBalance == null) {
            return null
        }

        val ceiling = minimumBalance.multiplyByRate(
            BigDecimal.parseString(account.warningThresholdRatio.toString()),
        )

        return when {
            currentBalance < minimumBalance -> AlertLevel.CRITICAL
            currentBalance <= ceiling -> AlertLevel.WARNING
            else -> AlertLevel.OK
        }
    }
}
