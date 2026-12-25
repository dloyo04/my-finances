package com.nomoney.goals.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.goals.domain.ContributionSource
import com.nomoney.goals.domain.GoalContribution
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.time.Instant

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
