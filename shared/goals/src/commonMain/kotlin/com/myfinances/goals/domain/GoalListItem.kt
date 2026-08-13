package com.myfinances.goals.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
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
    val currentAmount: Money,
    val percentComplete: BigDecimal,
    val state: GoalState,
    val targetDate: LocalDate?,
    val isOverdue: Boolean,
    val linkedAccountName: String?,
)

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
