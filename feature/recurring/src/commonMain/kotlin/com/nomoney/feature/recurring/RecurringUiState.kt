package com.nomoney.feature.recurring

import com.nomoney.categorization.domain.Category
import com.nomoney.ledger.domain.Account
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.recurring.domain.EntryDirection
import com.nomoney.recurring.domain.RecurringFrequency
import com.nomoney.recurring.domain.RecurringTemplateStatus
import kotlinx.datetime.LocalDate

enum class RecurringFilter(val label: String) {
    ACTIVE("Activas"),
    INSTALLMENTS("Cuotas"),
    PAUSED("Pausadas"),
    HISTORY("Historial"),
}

data class RecurringRowItem(
    val id: String,
    val name: String,
    val amount: Money,
    val direction: EntryDirection,
    val frequency: RecurringFrequency,
    val status: RecurringTemplateStatus,
    val accountName: String,
    val categoryId: String?,
    val categoryName: String?,
    val nextDate: LocalDate,
    val endDate: LocalDate? = null,
    val installmentBadge: String? = null,
    val daysUntilNext: Int,
    val isDueNow: Boolean,
)

data class DetectedSubscription(
    val payee: String,
    val amount: Money,
    val entryCount: Int,
)

fun interface DetectedSubscriptionsLoader {
    suspend fun load(): List<DetectedSubscription>
}

data class RecurringUiState(
    val isLoading: Boolean = true,
    val filter: RecurringFilter = RecurringFilter.ACTIVE,
    val baseCurrency: CurrencyCode = CurrencyCode("USD"),
    val monthlyExpenseBurn: Money = Money.zero(CurrencyCode("USD")),
    val monthlyIncomeEstimate: Money = Money.zero(CurrencyCode("USD")),
    val items: List<RecurringRowItem> = emptyList(),
    val dueCount: Int = 0,
    val detectedSubscriptions: List<DetectedSubscription> = emptyList(),
    val activeAccounts: List<Account> = emptyList(),
    val activeCategories: List<Category> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)
