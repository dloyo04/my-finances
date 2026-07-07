package com.myfinances.ledger.usecase

import com.myfinances.ledger.repository.AccountRepository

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
        // The "last active account" guard is enforced inside a single atomic UPDATE
        // (see AccountRepository.archiveIfNotLastActive), so there is no read-then-write
        // window for a concurrent call to race against.
        val archived = accountRepository.archiveIfNotLastActive(accountId)
        return if (archived) Result.Archived else Result.CannotArchiveLastActiveAccount
    }
}
