package com.myfinances.onboarding.domain

import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * First-run account details, owned by onboarding — constructs a `ledger.domain.Account`
 * internally rather than requiring the caller to depend on `:shared:ledger`'s domain type.
 */
data class FirstAccountInput(
    val id: String,
    val name: String,
    val accountType: AccountType,
    val currency: CurrencyCode,
    val openingBalance: Money,
    val openingDate: LocalDate,
)

/**
 * First-run income source details, owned by onboarding — mirrors [FirstAccountInput].
 */
data class FirstIncomeSourceInput(
    val id: String,
    val name: String,
)

/**
 * Input for [SetupUseCase]: the first account (required), the base currency choice
 * (required), and an optional first income source (R-ONB-13).
 */
data class SetupInput(
    val account: FirstAccountInput,
    val baseCurrency: CurrencyCode,
    val incomeSource: FirstIncomeSourceInput? = null,
)
