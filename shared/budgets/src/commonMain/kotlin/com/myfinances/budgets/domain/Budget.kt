package com.myfinances.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * A monthly **assigned** amount for a single category — YNAB-style available-to-budget
 * (§2 of the ynab-splits-networth delta spec, R-BUD-10). [limit] is the amount assigned to
 * [categoryId] for [month]; `AvailableToBudgetService` folds it together with rollover and
 * spend to derive that category's actual available balance (see `:shared:budgets`'
 * `AvailableToBudgetService`).
 *
 * [month] is always the FIRST DAY of the target calendar month — the project's existing
 * convention for month-granularity dates (see `ProfitAndLossService.previousMonthRange` in
 * `:shared:reporting`). At most one [Budget] may exist per (categoryId, month) pair; this
 * is enforced at the DATABASE level (see `BudgetEntity`'s unique index), not only checked
 * in the use case, so two concurrent creates can never both succeed.
 *
 * Budgets are HARD-DELETED (see `DeleteBudgetUseCase`), unlike Account/Category/IncomeSource/
 * ExchangeRateSource which are soft-deleted. Rationale: nothing in the domain stores a
 * `budgetId` foreign key — no ledger entry, posting, or report ever references a Budget by
 * id — so deleting one carries zero referential-integrity risk. A budget is a per-month
 * planning record, not an audit trail; if it turns out to be needed again, recreating it
 * with the same categoryId+month reproduces the same fact.
 */
data class Budget(
    val id: String,
    val categoryId: String,
    val month: LocalDate,
    val limit: Money,
) {
    init {
        require(month.dayOfMonth == 1) {
            "Budget.month must be the first day of the month, got $month"
        }
        require(limit.amount >= BigDecimal.ZERO) {
            "Budget limit must not be negative, got ${limit.amount}"
        }
    }
}
