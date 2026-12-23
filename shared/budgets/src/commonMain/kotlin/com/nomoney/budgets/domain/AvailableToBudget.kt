package com.nomoney.budgets.domain

import com.nomoney.money.Money
import kotlinx.datetime.LocalDate

/**
 * A single category's YNAB-style available-to-budget figures for one month
 * (§5 of the ynab-splits-networth design; R-BUD-12/13).
 *
 * [available] = [rolloverIn] + [assigned] - [spent]. When [available] is negative the
 * category is overspent for the month; that overspend does NOT roll forward into the same
 * category's [rolloverIn] next month — it reduces the following month's
 * [AvailableToBudgetResult.readyToAssign] instead (see `AvailableToBudgetService`).
 */
data class CategoryAvailability(
    val categoryId: String,
    val rolloverIn: Money,
    val assigned: Money,
    val spent: Money,
    val available: Money,
)

/**
 * The result of [AvailableToBudgetService.summarize] for one target month: every category's
 * [CategoryAvailability] plus the derived Ready-to-Assign figure (R-BUD-14). Never persisted —
 * both are always recomputed from `Budget` assignment rows, category spend, and live account
 * balances (R-BUD-17).
 */
data class AvailableToBudgetResult(
    val month: LocalDate,
    val perCategory: List<CategoryAvailability>,
    val readyToAssign: Money,
    val excludesOtherCurrencies: Boolean = false,
)
