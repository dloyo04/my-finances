package com.myfinances.ledger.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money

/**
 * Converts a persisted [CategoryAllocationEntity] back into the domain [CategoryAllocation]
 * it represents.
 *
 * [CategoryAllocationEntity.amount] is restored from its full-precision string form via
 * `BigDecimal.parseString(...)` — never rounded.
 */
fun CategoryAllocationEntity.toDomain(): CategoryAllocation = CategoryAllocation(
    categoryId = categoryId,
    amount = Money(BigDecimal.parseString(amount), CurrencyCode(currencyCode)),
)

/**
 * Converts a domain [CategoryAllocation] into its Room persistence adapter.
 *
 * A [CategoryAllocation] carries no identity or entry reference of its own — [id] and
 * [ledgerEntryId] are supplied by the caller (mirrors how [Posting] rows are keyed).
 */
fun CategoryAllocation.toEntity(id: String, ledgerEntryId: String): CategoryAllocationEntity = CategoryAllocationEntity(
    id = id,
    ledgerEntryId = ledgerEntryId,
    categoryId = categoryId,
    amount = amount.amount.toStringExpanded(),
    currencyCode = amount.currency.value,
)
