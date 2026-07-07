package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money

/**
 * Pure domain service: derives an account's current balance from its postings (R2, R-ACC-08).
 *
 * Formula:
 *   balance = openingBalance + Σ posting.amount
 *             for all postings where:
 *               - posting.accountId == account.id
 *               - posting's parent LedgerEntry is NOT archived
 *
 * This service is stateless and has NO I/O; it can be called with any subset
 * of postings — the caller is responsible for providing the right set.
 */
class BalanceService {

    /**
     * Calculates the current balance of [account] given its [postings].
     *
     * @param account     The account whose balance to compute.
     * @param postings    All postings (with their parent entry's archive flag) relevant
     *                    to this account. May include postings for other accounts —
     *                    they will be ignored.
     * @return            The derived balance in [account]'s own currency.
     */
    fun calculateBalance(
        account: Account,
        postings: List<PostingWithArchiveFlag>,
    ): Money {
        val sum = postings
            .filter { it.posting.accountId == account.id && !it.entryIsArchived }
            .onEach {
                require(it.posting.currency == account.currency) {
                    "Posting ${it.posting.id} currency ${it.posting.currency} does not match account currency ${account.currency}"
                }
            }
            .fold(BigDecimal.ZERO) { acc, item -> acc.add(item.posting.amount) }

        return Money(
            amount = account.openingBalance.amount.add(sum),
            currency = account.currency,
        )
    }
}
