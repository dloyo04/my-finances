package com.myfinances.feature.accounts

import androidx.compose.runtime.Immutable
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AlertLevel
import com.myfinances.ledger.domain.Profile
import com.myfinances.money.Money

@Immutable
data class AccountBalanceItem(
    val account: Account,
    val balance: Money,
    val alertLevel: AlertLevel? = null,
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
