package com.nomoney.budgets.usecase

import com.nomoney.money.Money
import com.nomoney.reporting.domain.CategoryBreakdownEntry
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

internal fun findCategoryAmount(nodes: List<CategoryBreakdownEntry>, categoryId: String): Money? {
    for (node in nodes) {
        if (node.categoryId == categoryId) return node.amount
        findCategoryAmount(node.children, categoryId)?.let { return it }
    }
    return null
}

internal fun lastDayOfMonth(firstOfMonth: LocalDate): LocalDate =
    firstOfMonth.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1))
