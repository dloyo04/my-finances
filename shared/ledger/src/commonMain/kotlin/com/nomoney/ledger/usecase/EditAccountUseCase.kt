package com.nomoney.ledger.usecase

import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money

/**
 * Updates the details of an existing account, including its name, type, currency,
 * profile, and minimum-balance alert settings.
 */
class EditAccountUseCase(
    private val accountRepository: AccountRepository,
) {
    sealed class Result {
        /** The account was successfully updated. */
        data object Updated : Result()

        /** No account exists with the given ID. */
        data object AccountNotFound : Result()

        /** The proposed name is blank. */
        data object BlankName : Result()

        data object CurrencyChangeRejected : Result()
    }

    suspend operator fun invoke(
        accountId: String,
        name: String,
        accountType: AccountType,
        currency: CurrencyCode? = null,
        profileId: String? = null,
        updateAlert: Boolean = false,
        alertEnabled: Boolean = false,
        minimumBalance: Money? = null,
        updateDisplayCurrency: Boolean = false,
        displayCurrency: CurrencyCode? = null,
    ): Result {
        if (name.isBlank()) {
            return Result.BlankName
        }
        val account = accountRepository.getById(accountId) ?: return Result.AccountNotFound
        val targetCurrency = currency ?: account.currency
        if (targetCurrency != account.currency && account.minimumBalance != null) {
            return Result.CurrencyChangeRejected
        }
        val updatedOpening = if (targetCurrency != account.currency) {
            Money(account.openingBalance.amount, targetCurrency)
        } else {
            account.openingBalance
        }
        val resolvedMinimum = when {
            updateAlert -> minimumBalance?.let { Money(it.amount, targetCurrency) }
            targetCurrency != account.currency -> account.minimumBalance?.let { Money(it.amount, targetCurrency) }
            else -> account.minimumBalance
        }
        val resolvedDisplayCurrency = when {
            updateDisplayCurrency -> displayCurrency?.takeUnless { it == targetCurrency }
            else -> account.displayCurrency?.takeUnless { it == targetCurrency }
        }
        val updated = account.copy(
            name = name,
            accountType = accountType,
            currency = targetCurrency,
            openingBalance = updatedOpening,
            profileId = profileId ?: account.profileId,
            alertEnabled = if (updateAlert) alertEnabled else account.alertEnabled,
            minimumBalance = resolvedMinimum,
            displayCurrency = resolvedDisplayCurrency,
        )
        return if (accountRepository.updateSafely(account, updated)) Result.Updated
        else Result.CurrencyChangeRejected
    }
}
