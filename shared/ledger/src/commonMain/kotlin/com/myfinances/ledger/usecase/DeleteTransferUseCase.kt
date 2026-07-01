package com.myfinances.ledger.usecase

import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.repository.LedgerEntryRepository

/**
 * Deletes a transfer by soft-deleting its [com.myfinances.ledger.domain.LedgerEntry].
 *
 * Both legs are reversed together: [com.myfinances.ledger.domain.BalanceService] excludes
 * every posting belonging to an archived entry, so archiving the transfer entry removes
 * both the debit and credit leg from the derived balance in one atomic step.
 */
class DeleteTransferUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {

    sealed class Result {
        /** The transfer was soft-deleted; both legs are reversed. */
        data object Deleted : Result()

        /** The entry exists but is not a transfer. */
        data object NotATransfer : Result()

        /** No entry with the given id exists. */
        data object NotFound : Result()
    }

    suspend operator fun invoke(entryId: String): Result {
        val entry = ledgerEntryRepository.getById(entryId) ?: return Result.NotFound
        if (entry.entryType != EntryType.TRANSFER) {
            return Result.NotATransfer
        }
        ledgerEntryRepository.softDelete(entryId)
        return Result.Deleted
    }
}
