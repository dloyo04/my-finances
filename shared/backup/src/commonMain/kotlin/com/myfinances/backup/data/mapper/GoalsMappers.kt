package com.myfinances.backup.data.mapper

import com.myfinances.backup.data.dto.GoalContributionDto
import com.myfinances.backup.data.dto.SavingsGoalDto
import com.myfinances.backup.data.dto.toDomain
import com.myfinances.backup.data.dto.toDto
import com.myfinances.goals.domain.ContributionSource
import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.SavingsGoal

fun SavingsGoal.toDto(): SavingsGoalDto = SavingsGoalDto(
    id = id,
    name = name,
    targetAmount = targetAmount.toDto(),
    currentAmount = currentAmount.toDto(),
    targetDate = targetDate,
    accountId = accountId,
    archivedAt = archivedAt,
)

fun SavingsGoalDto.toDomain(): SavingsGoal = SavingsGoal(
    id = id,
    name = name,
    targetAmount = targetAmount.toDomain(),
    currentAmount = currentAmount.toDomain(),
    targetDate = targetDate,
    accountId = accountId,
    archivedAt = archivedAt,
)

fun GoalContribution.toDto(): GoalContributionDto = GoalContributionDto(
    id = id,
    goalId = goalId,
    delta = delta.toDto(),
    note = note,
    source = source.name,
    relatedTransactionId = relatedTransactionId,
    createdAt = createdAt,
)

fun GoalContributionDto.toDomain(): GoalContribution = GoalContribution(
    id = id,
    goalId = goalId,
    delta = delta.toDomain(),
    note = note,
    source = ContributionSource.valueOf(source),
    relatedTransactionId = relatedTransactionId,
    createdAt = createdAt,
)
