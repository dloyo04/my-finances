package com.myfinances.reporting.domain

import com.myfinances.money.Money

/**
 * One node of a P&L category drill-down.
 *
 * [amount] is the sum of every ledger entry posted directly to [categoryId] PLUS the (already
 * rolled up) [amount] of every entry in [children] — mirroring `Category`'s parent/child
 * self-reference (`Category.parentId`) so a parent category's total always includes its
 * descendants' spend/income.
 */
data class CategoryBreakdownEntry(
    val categoryId: String,
    val categoryName: String,
    val amount: Money,
    val children: List<CategoryBreakdownEntry>,
)
