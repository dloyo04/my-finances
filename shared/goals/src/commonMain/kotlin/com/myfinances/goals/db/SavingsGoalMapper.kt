package com.myfinances.goals.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.SavingsGoal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/** Converts a persisted [SavingsGoalEntity] back into the domain [SavingsGoal] it represents. */
fun SavingsGoalEntity.toDomain(): SavingsGoal = SavingsGoal(
    id = id,
    name = name,
    targetAmount = Money(BigDecimal.parseString(targetAmount), CurrencyCode(targetCurrency)),
    currentAmount = Money(BigDecimal.parseString(currentAmount), CurrencyCode(targetCurrency)),
    targetDate = targetDate?.let { LocalDate.parse(it) },
    accountId = accountId,
    archivedAt = archivedAt?.let { LocalDate.parse(it) },
)

/** Converts a domain [SavingsGoal] into its Room persistence adapter. */
fun SavingsGoal.toEntity(): SavingsGoalEntity = SavingsGoalEntity(
    id = id,
    name = name,
    targetAmount = targetAmount.amount.toStringExpanded(),
    targetCurrency = targetAmount.currency.value,
    currentAmount = currentAmount.amount.toStringExpanded(),
    targetDate = targetDate?.toString(),
    accountId = accountId,
    archivedAt = archivedAt?.toString(),
)
