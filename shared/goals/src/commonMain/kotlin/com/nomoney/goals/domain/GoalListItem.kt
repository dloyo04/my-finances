package com.nomoney.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate

/**
 * One savings goal's read-model row, the shape `GetGoalsUseCase` returns so a screen can
 * render every state (active, completed, archived) from one list without a second round
 * trip per state.
 */
data class GoalListItem(
    val goalId: String,
    val name: String,
    val targetAmount: Money,
    val progress: GoalListProgress,
    val state: GoalState,
    val targetDate: LocalDate?,
    val isOverdue: Boolean,
    val linkedAccountName: String?,
) {
    val currentAmount: Money? get() = (progress as? GoalListProgress.Available)?.amount
    val percentComplete: BigDecimal? get() = (progress as? GoalListProgress.Available)?.percentComplete
}

sealed interface GoalListProgress {
    data class Available(val amount: Money, val percentComplete: BigDecimal) : GoalListProgress
    data object Unavailable : GoalListProgress
}

/**
 * A goal's derived status. Never stored — [SavingsGoal] carries no status field, only
 * [SavingsGoal.archivedAt]; [GoalState.Completed] is derived purely from live progress
 * reaching 100%, and [GoalState.Archived] from [SavingsGoal.archivedAt] being set.
 */
enum class GoalState {
    Active,
    Completed,
    Archived,
}
