package com.nomoney.feature.quickentry

import androidx.compose.runtime.Immutable
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.categorization.domain.Category
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.DebtDirection
import kotlinx.datetime.LocalDate

enum class QuickEntryMode(val label: String) {
    EXPENSE("Gasto"),
    INCOME("Ingreso"),
    TRANSFER("Cambio"),
}

enum class QuickEntryRateSource(val label: String) {
    BCV("BCV"),
    USDT("USDT"),
}

@Immutable
data class QuickEntrySplitDraft(
    val categoryId: String,
    val rawAmount: String,
)

@Immutable
data class QuickEntryTemplate(
    val title: String,
    val amount: String,
    val currency: String,
    val categoryName: String,
)

@Immutable
data class QuickEntryPrefill(
    val mode: QuickEntryMode = QuickEntryMode.EXPENSE,
    val amount: String = "",
    val currencyCode: String = "USD",
    val categoryName: String? = null,
    val accountName: String? = null,
    val note: String? = null,
    val favoriteAccountId: String? = null,
    val review: QuickEntryReview? = null,
)

@Immutable
data class QuickEntryReview(
    val draftId: String,
    val profileId: String?,
    val accountId: String?,
    val date: LocalDate?,
    val currency: String,
    val fromStatement: Boolean,
    val categoryId: String? = null,
)

@Immutable
data class QuickEntryUiState(
    val mode: QuickEntryMode = QuickEntryMode.EXPENSE,
    val rawAmount: String = "0",
    val currencyCode: String = "USD",
    val accounts: List<Account> = emptyList(),
    val selectedAccountId: String? = null,
    val destinationAccountId: String? = null,
    val transferReceivedRaw: String = "",
    val transferFeeRaw: String = "",
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: String? = null,
    val suggestedCategoryIds: List<String> = emptyList(),
    val isSuggestingCategories: Boolean = false,
    val review: QuickEntryReview? = null,
    val splitAllocations: List<QuickEntrySplitDraft> = emptyList(),
    val tags: List<String> = emptyList(),
    val existingTags: List<String> = emptyList(),
    val debtEnabled: Boolean = false,
    val debtDirection: DebtDirection = DebtDirection.OWED_TO_ME,
    val debtCounterparty: String = "",
    val bcvUsdRate: BigDecimal? = null,
    val usdtRate: BigDecimal? = null,
    val rateSource: QuickEntryRateSource = QuickEntryRateSource.BCV,
    val note: String = "",
    val selectedDate: LocalDate? = null,
    val selectedHour: Int? = null,
    val selectedMinute: Int? = null,
    val showNoteInput: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
)
