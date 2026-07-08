package com.myfinances.budgets.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * Pure domain service computing YNAB-style available-to-budget figures (§5 of the
 * ynab-splits-networth design; R-BUD-12..16, CC-10).
 *
 * `rolloverIn` cannot be read back from a persisted value (R-BUD-17 forbids a stored
 * rollover/available entity), so it is DERIVED by folding a forward recurrence across every
 * month from a category's earliest activity through the target month:
 *  - `rolloverIn(c, m0) = 0`
 *  - `available(c, mi) = rolloverIn(c, mi) + assigned(c, mi) - spent(c, mi)`
 *  - `rolloverIn(c, mi+1) = max(0, available(c, mi))` — positive leftover rolls forward.
 *  - `overspend(c, mi) = max(0, -available(c, mi))` — overspend does NOT roll into the same
 *    category; it resets to 0 next month and instead reduces next month's Ready-to-Assign.
 *
 * No I/O — takes assignment/spend figures and account balances as plain inputs (CC-10).
 */
class AvailableToBudgetService {

    /**
     * Computes availability for every category with activity at or before [targetMonth], plus
     * the derived Ready-to-Assign for [targetMonth] (R-BUD-14):
     * `RTA(M) = Σ eligibleAccountBalances(M) − Σ_c max(0, available(c, M)) − Σ_c overspend(c, M-1)`.
     *
     * @param assignedByMonth Budget assignment rows (R-BUD-10), grouped by first-of-month.
     * @param spentByMonth Category spend (split-aware, R-TXN-17), grouped by first-of-month.
     * @param eligibleAccountBalances Liquid, non-archived, base-currency account balances only
     *   (R-BUD-15) — the caller is responsible for that filtering; foreign-currency accounts
     *   MUST already be excluded here, never converted.
     */
    fun summarize(
        targetMonth: LocalDate,
        assignedByMonth: Map<LocalDate, Map<String, Money>>,
        spentByMonth: Map<LocalDate, Map<String, Money>>,
        eligibleAccountBalances: List<Money>,
        baseCurrency: CurrencyCode = CurrencyCode("USD"),
    ): AvailableToBudgetResult {
        val categoryIds = (assignedByMonth.values.flatMap { it.keys } + spentByMonth.values.flatMap { it.keys })
            .toSortedSet()

        val perCategory = mutableListOf<CategoryAvailability>()
        var committedInTargetMonth = Money.zero(baseCurrency)
        var overspendInPreviousMonth = Money.zero(baseCurrency)

        for (categoryId in categoryIds) {
            val firstMonth = firstActivityMonth(categoryId, targetMonth, assignedByMonth, spentByMonth) ?: continue

            var rolloverIn = Money.zero(baseCurrency)
            var assigned = Money.zero(baseCurrency)
            var spent = Money.zero(baseCurrency)
            var available = Money.zero(baseCurrency)
            var month = firstMonth

            while (true) {
                assigned = assignedByMonth[month]?.get(categoryId) ?: Money.zero(baseCurrency)
                spent = spentByMonth[month]?.get(categoryId) ?: Money.zero(baseCurrency)
                available = rolloverIn + assigned - spent

                if (month == previousMonth(targetMonth)) {
                    overspendInPreviousMonth += overspendOf(available)
                }
                if (month == targetMonth) break

                rolloverIn = positivePartOf(available)
                month = nextMonth(month)
            }

            perCategory += CategoryAvailability(
                categoryId = categoryId,
                rolloverIn = rolloverIn,
                assigned = assigned,
                spent = spent,
                available = available,
            )
            committedInTargetMonth += positivePartOf(available)
        }

        val eligibleTotal = eligibleAccountBalances.fold(Money.zero(baseCurrency)) { acc, balance -> acc + balance }
        val readyToAssign = eligibleTotal - committedInTargetMonth - overspendInPreviousMonth

        return AvailableToBudgetResult(month = targetMonth, perCategory = perCategory, readyToAssign = readyToAssign)
    }

    private fun firstActivityMonth(
        categoryId: String,
        targetMonth: LocalDate,
        assignedByMonth: Map<LocalDate, Map<String, Money>>,
        spentByMonth: Map<LocalDate, Map<String, Money>>,
    ): LocalDate? {
        val activityMonths = (assignedByMonth.keys.filter { categoryId in assignedByMonth.getValue(it) } +
            spentByMonth.keys.filter { categoryId in spentByMonth.getValue(it) })
            .filter { it <= targetMonth }
        return activityMonths.minOrNull()
    }

    private fun positivePartOf(money: Money): Money =
        if (money.amount > BigDecimal.ZERO) money else Money.zero(money.currency)

    private fun overspendOf(available: Money): Money =
        if (available.amount < BigDecimal.ZERO) Money(available.amount.negate(), available.currency) else Money.zero(available.currency)

    private fun nextMonth(date: LocalDate): LocalDate =
        if (date.monthNumber == 12) LocalDate(date.year + 1, 1, 1) else LocalDate(date.year, date.monthNumber + 1, 1)

    private fun previousMonth(date: LocalDate): LocalDate =
        if (date.monthNumber == 1) LocalDate(date.year - 1, 12, 1) else LocalDate(date.year, date.monthNumber - 1, 1)
}
