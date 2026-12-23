package com.nomoney.ledger.usecase

import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.ledger.repository.LedgerEntryRepository

/**
 * Updates an existing ledger entry, blocking edits to reconciliation adjustment entries,
 * archived entries, and edits that would change an entry's [EntryType].
 *
 * Adjustment entries are created by [com.nomoney.ledger.domain.ReconciliationService]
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

        /** The edit would change [LedgerEntry.entryType], which is structurally immutable. */
        data object CannotChangeEntryType : Result()

        /** The stored entry is archived (soft-deleted) and cannot be edited. */
        data object CannotEditArchivedEntry : Result()
    }

    suspend operator fun invoke(entry: LedgerEntry): Result {
        val existing = ledgerEntryRepository.getById(entry.id) ?: return Result.NotFound
        if (existing.entryType == EntryType.ADJUSTMENT) {
            return Result.CannotEditReconciliationAdjustment
        }
        // Reads the STORED entry's archivedAt, never the incoming one — otherwise a caller
        // could unarchive a soft-deleted entry simply by submitting archivedAt = null.
        if (existing.archivedAt != null) {
            return Result.CannotEditArchivedEntry
        }
        if (entry.entryType != existing.entryType) {
            return Result.CannotChangeEntryType
        }
        // Unconditional and idempotent: any edit invalidates a prior reconciliation.
        // Forward-looking — no v1 writer sets RECONCILED yet, but v2 bank-sync will.
        ledgerEntryRepository.update(entry.copy(
            reconciliationStatus = ReconciliationStatus.UNRECONCILED,
            tagsKnown = if (entry.tags == existing.tags) existing.tagsKnown else entry.tagsKnown,
            debtInfoKnown = if (entry.debtInfo == existing.debtInfo) existing.debtInfoKnown else entry.debtInfoKnown,
        ))
        return Result.Updated
    }
}
