package com.myfinances.ledger.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode

/**
 * Converts a persisted [PostingEntity] back into the domain [Posting] it represents.
 *
 * [PostingEntity.amount] is restored from its full-precision string form via
 * `BigDecimal.parseString(...)` — never rounded.
 */
fun PostingEntity.toDomain(): Posting = Posting(
    id = id,
    ledgerEntryId = ledgerEntryId,
    accountId = accountId,
    amount = BigDecimal.parseString(amount),
    currency = CurrencyCode(currencyCode),
)

/**
 * Converts a domain [Posting] into its Room persistence adapter.
 *
 * [Posting.amount] is stored as a full-precision string via `toStringExpanded()`.
 */
fun Posting.toEntity(): PostingEntity = PostingEntity(
    id = id,
    ledgerEntryId = ledgerEntryId,
    accountId = accountId,
    amount = amount.toStringExpanded(),
    currencyCode = currency.value,
)
