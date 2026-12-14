package com.myfinances.ledger.usecase

import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.money.Money

/**
 * Updates the details of an existing account.
 *
 * Changes to the account's name, type, profile, or minimum-balance alert settings are supported.
 * Changing the account's currency is not allowed in order to preserve historical transaction consistency.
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
    }

    suspend operator fun invoke(
        accountId: String,
        name: String,
        accountType: AccountType,
        profileId: String? = null,
        updateAlert: Boolean = false,
        alertEnabled: Boolean = false,
        minimumBalance: Money? = null,
    ): Result {
        if (name.isBlank()) {
            return Result.BlankName
        }
        val account = accountRepository.getById(accountId) ?: return Result.AccountNotFound
        val updated = account.copy(
            name = name,
            accountType = accountType,
            profileId = profileId ?: account.profileId,
            alertEnabled = if (updateAlert) alertEnabled else account.alertEnabled,
            minimumBalance = if (updateAlert) minimumBalance else account.minimumBalance,
        )
        accountRepository.update(updated)
        return Result.Updated
    }
}
