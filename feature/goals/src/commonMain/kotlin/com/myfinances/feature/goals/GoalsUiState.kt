package com.myfinances.feature.goals

import com.myfinances.goals.domain.GoalContribution
import com.myfinances.goals.domain.GoalListItem
import com.myfinances.goals.domain.GoalState
import com.myfinances.ledger.domain.Account
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

enum class GoalsFilter(val label: String, val state: GoalState) {
    ACTIVE("Activas", GoalState.Active),
    COMPLETED("Completadas", GoalState.Completed),
    ARCHIVED("Archivadas", GoalState.Archived),
}

data class GoalEnrichedItem(
    val item: GoalListItem,
    val remainingAmount: Money,
    val averageMonthlyContribution: Money? = null,
    val estimatedCompletionDate: LocalDate? = null,
    val requiredMonthlyToHitTarget: Money? = null,
    val contributions: List<GoalContribution> = emptyList(),
)

data class GoalsUiState(
    val isLoading: Boolean = true,
    val filter: GoalsFilter = GoalsFilter.ACTIVE,
    val baseCurrency: CurrencyCode = CurrencyCode("USD"),
    val activeSavedTotal: Money = Money.zero(CurrencyCode("USD")),
    val activeTargetTotal: Money = Money.zero(CurrencyCode("USD")),
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val goals: List<GoalEnrichedItem> = emptyList(),
    val activeAccounts: List<Account> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)
