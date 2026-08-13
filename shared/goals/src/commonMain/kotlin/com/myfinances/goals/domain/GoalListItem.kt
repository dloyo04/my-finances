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
    /**
     * Null when progress cannot be expressed as a percentage because [currentAmount] and
     * [targetAmount] are in different currencies — a linked goal whose account's currency
     * was changed after the link was made. The row still carries its name and both amounts
     * so a screen can show it and say why it cannot be measured, rather than the whole list
     * failing over one unreadable goal.
     */
    val percentComplete: BigDecimal?,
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
