package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode

/**
 * The atomic ledger effect: "account [accountId] changed by [amount] in [currency]."
 *
 * [amount] is a signed BigDecimal:
 *  - positive = account balance increases (income credit, transfer credit leg)
 *  - negative = account balance decreases (expense debit, transfer debit leg)
 *
 * Invariant: [amount] must not be zero (CC-01).
 * [currency] is denormalized from the account's own currency (R12, guards historical correctness).
 */
data class Posting(
    val id: String,
    val ledgerEntryId: String,
    val accountId: String,
    val amount: BigDecimal,
    val currency: CurrencyCode,
) {
    init {
        require(amount.compareTo(BigDecimal.ZERO) != 0) {
            "Posting amount must not be zero (CC-01)"
        }
    }
}
