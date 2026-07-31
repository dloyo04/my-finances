package com.myfinances.onboarding.domain

import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

/**
 * First-run account details, owned by onboarding.
 *
 * Every type in this constructor is one onboarding either owns ([FirstAccountType]) or
 * receives through an `api` dependency ([Money], [CurrencyCode]). `:shared:ledger` is an
 * `implementation` dependency and stays out of the signature — the KDoc here used to claim
 * that boundary while `accountType` punched straight through it.
 */
data class FirstAccountInput(
    val id: String,
    val name: String,
    val accountType: FirstAccountType,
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
) {
    companion object {
        /**
         * The id a first-run income source takes, derived from the account it accompanies.
         *
         * It lives here rather than at the call site because BOTH sides need it: the caller
         * builds the input with it, and [SetupUseCase] needs it to find a source a previous
         * attempt created even when this run omits one — which is what happens when the user
         * clears the field before retrying. Two copies of this rule would let a cleared
         * income source quietly survive.
         */
        fun idFor(accountId: String): String = "$accountId-income"
    }
}

/**
 * Input for [SetupUseCase]: the first account (required), the base currency choice
 * (required), and an optional first income source.
 */
data class SetupInput(
    val account: FirstAccountInput,
    val baseCurrency: CurrencyCode,
    val incomeSource: FirstIncomeSourceInput? = null,
)
