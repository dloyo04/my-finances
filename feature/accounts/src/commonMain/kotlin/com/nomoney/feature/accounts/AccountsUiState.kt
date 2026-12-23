package com.nomoney.feature.accounts

import androidx.compose.runtime.Immutable
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AlertLevel
import com.nomoney.ledger.domain.Profile
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.money.Money

@Immutable
data class AccountBalanceItem(
    val account: Account,
    val balance: Money,
    val alertLevel: AlertLevel? = null,
    val monthlyIncome: Money = Money.zero(account.currency),
    val monthlyExpense: Money = Money.zero(account.currency),
    val movements: List<LedgerEntry> = emptyList(),
)

@Immutable
data class AccountsUiState(
    val accounts: List<AccountBalanceItem> = emptyList(),
    val profiles: List<Profile> = emptyList(),
    val activeProfileId: String? = null,
    val isLoading: Boolean = true,
    val message: String? = null,
    val errorMessage: String? = null,
)
