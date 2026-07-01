package com.myfinances.ledger.usecase

import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository

/**
 * Updates an existing ledger entry, blocking edits to reconciliation adjustment entries.
 *
 * Adjustment entries are created by [com.myfinances.ledger.domain.ReconciliationService]
 * to correct drift between the derived and real balance; editing one directly would
 * break the reconciliation invariant, so it is rejected here instead.
 */
class EditTransactionUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {

    sealed class Result {
        /** The entry was updated. */
        data object Updated : Result()

        /** The entry is a reconciliation adjustment and cannot be edited directly. */
        data object CannotEditReconciliationAdjustment : Result()

        /** No entry with the given id exists. */
        data object NotFound : Result()
    }

    suspend operator fun invoke(entry: LedgerEntry): Result {
        val existing = ledgerEntryRepository.getById(entry.id) ?: return Result.NotFound
        if (existing.entryType == EntryType.ADJUSTMENT) {
            return Result.CannotEditReconciliationAdjustment
        }
        ledgerEntryRepository.update(entry)
        return Result.Updated
    }
}
