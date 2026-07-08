package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money

/**
 * One slice of a split [LedgerEntry]'s single posting attributed to a category.
 *
 * A split entry distributes its category attribution across several allocations while
 * keeping exactly one posting (see [LedgerEntry] for the discriminated single/split shape).
 * [amount] must be strictly positive: a zero or negative slice is not a meaningful
 * allocation, and a negative slice would let one category's spend offset another's.
 */
data class CategoryAllocation(
    val categoryId: String,
    val amount: Money,
) {
    init {
        require(amount.amount > BigDecimal.ZERO) {
            "Category allocation amount must be positive, got ${amount.amount}"
        }
    }
}
