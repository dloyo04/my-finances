package com.myfinances.budgets.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.budgets.domain.Budget
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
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
