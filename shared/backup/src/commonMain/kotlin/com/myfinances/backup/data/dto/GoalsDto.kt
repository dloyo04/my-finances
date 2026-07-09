package com.myfinances.backup.data.dto

import com.myfinances.backup.data.serialization.InstantIsoSerializer
import com.myfinances.backup.data.serialization.LocalDateIsoSerializer
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class SavingsGoalDto(
    val id: String,
    val name: String,
    val targetAmount: MoneyDto,
    val currentAmount: MoneyDto,
    @Serializable(with = LocalDateIsoSerializer::class)
    val targetDate: LocalDate? = null,
    val accountId: String? = null,
    @Serializable(with = LocalDateIsoSerializer::class)
    val archivedAt: LocalDate? = null,
)

@Serializable
data class GoalContributionDto(
    val id: String,
    val goalId: String,
    val delta: MoneyDto,
    val note: String? = null,
    val source: String,
    val relatedTransactionId: String? = null,
    @Serializable(with = InstantIsoSerializer::class)
    val createdAt: Instant,
)

@Serializable
data class GoalsPayload(
    val goals: List<SavingsGoalDto>,
    val contributions: List<GoalContributionDto>,
)
