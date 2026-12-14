package com.nomoney.ledger.usecase

import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.repository.LedgerEntryRepository

/**
 * Records a single-posting economic event (income or expense).
 *
 * Posting cardinality per entry type is already enforced by the [LedgerEntry]
 * constructor; this use case additionally restricts itself to INCOME/EXPENSE so that
 * transfers and reconciliation adjustments always go through their own dedicated flows
 * ([com.nomoney.ledger.usecase.CreateTransferUseCase], [com.nomoney.ledger.domain.ReconciliationService]).
 */
class CreateTransactionUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {
    suspend operator fun invoke(entry: LedgerEntry) {
        require(entry.entryType == EntryType.INCOME || entry.entryType == EntryType.EXPENSE) {
            "CreateTransactionUseCase only supports INCOME or EXPENSE entries, got ${entry.entryType}"
        }
        ledgerEntryRepository.saveEntry(entry)
    }
}
