package com.myfinances.ledger.usecase

import com.myfinances.ledger.repository.AccountRepository
import kotlinx.coroutines.flow.first

/**
 * Archives (soft-deletes) an account, enforcing that at least one active account must
 * always remain.
 */
class ArchiveAccountUseCase(
    private val accountRepository: AccountRepository,
) {

    sealed class Result {
        /** The account was archived. */
        data object Archived : Result()

        /** The account is the only remaining active account and cannot be archived. */
        data object CannotArchiveLastActiveAccount : Result()
    }

    suspend operator fun invoke(accountId: String): Result {
        val active = accountRepository.getActive().first()
        val isTheLastActiveAccount = active.size <= 1 && active.any { it.id == accountId }
        if (isTheLastActiveAccount) {
            return Result.CannotArchiveLastActiveAccount
        }
        accountRepository.archive(accountId)
        return Result.Archived
    }
}
