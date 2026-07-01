package com.myfinances.ledger.usecase

import com.myfinances.ledger.repository.LedgerEntryRepository

/**
 * Soft-deletes a ledger entry, requiring an explicit confirmation before the deletion
 * actually takes effect.
 *
 * Callers are expected to prompt the user for confirmation when [Result.RequiresConfirmation]
 * is returned, then call this use case again with `confirmed = true`.
 */
class DeleteTransactionUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {

    sealed class Result {
        /** The entry was soft-deleted. */
        data object Deleted : Result()

        /** The caller must confirm the deletion before it takes effect. */
        data object RequiresConfirmation : Result()
    }

    suspend operator fun invoke(entryId: String, confirmed: Boolean): Result {
        if (!confirmed) {
            return Result.RequiresConfirmation
        }
        ledgerEntryRepository.softDelete(entryId)
        return Result.Deleted
    }
}
