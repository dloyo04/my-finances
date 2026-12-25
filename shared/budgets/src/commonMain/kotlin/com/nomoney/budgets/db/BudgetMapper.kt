package com.nomoney.budgets.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.domain.Budget
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate

/** Converts a persisted [BudgetEntity] back into the domain [Budget] it represents. */
fun BudgetEntity.toDomain(): Budget = Budget(
    id = id,
    categoryId = categoryId,
    month = LocalDate.parse(month),
    limit = Money(BigDecimal.parseString(limitAmount), CurrencyCode(limitCurrency)),
)

/** Converts a domain [Budget] into its Room persistence adapter. */
fun Budget.toEntity(): BudgetEntity = BudgetEntity(
    id = id,
    categoryId = categoryId,
    month = month.toString(),
    limitAmount = limit.amount.toStringExpanded(),
    limitCurrency = limit.currency.value,
)
