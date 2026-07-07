package com.myfinances.ledger.usecase

import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.repository.AccountRepository

/**
 * Updates the details of an existing account.
 *
 * Changes to the account's name or type are supported. Changing the account's
 * currency is not allowed in order to preserve historical transaction consistency.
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
    ): Result {
        if (name.isNotBlank() == false) {
            return Result.BlankName
        }
        val account = accountRepository.getById(accountId) ?: return Result.AccountNotFound
        val updated = account.copy(
            name = name,
            accountType = accountType,
        )
        accountRepository.update(updated)
        return Result.Updated
    }
}
