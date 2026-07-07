package com.myfinances.goals.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.ContributionSource
import com.myfinances.goals.domain.GoalContribution
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant

/** Converts a persisted [GoalContributionEntity] back into the domain [GoalContribution] it represents. */
fun GoalContributionEntity.toDomain(): GoalContribution = GoalContribution(
    id = id,
    goalId = goalId,
    delta = Money(BigDecimal.parseString(delta), CurrencyCode(deltaCurrency)),
    note = note,
    source = ContributionSource.valueOf(source),
    relatedTransactionId = relatedTransactionId,
    createdAt = Instant.parse(createdAt),
)

/** Converts a domain [GoalContribution] into its Room persistence adapter. */
fun GoalContribution.toEntity(): GoalContributionEntity = GoalContributionEntity(
    id = id,
    goalId = goalId,
    delta = delta.amount.toStringExpanded(),
    deltaCurrency = delta.currency.value,
    note = note,
    source = source.name,
    relatedTransactionId = relatedTransactionId,
    createdAt = createdAt.toString(),
)
