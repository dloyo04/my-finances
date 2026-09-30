package com.myfinances.sources.usecase

import com.myfinances.ledger.repository.LedgerEntryRepository

/**
 * Whether an income source has any active (non-archived) movement recorded against it.
 *
 * A thin pass-through to [LedgerEntryRepository.hasActiveEntriesForIncomeSource] — no caching,
 * no re-query logic lives here. The "once per form open" discipline belongs to whichever
 * ViewModel calls this, not to the use case: a use case that cached its own answer would hide
 * a second call to itself, which is exactly the kind of query this module's boundary is meant
 * to keep visible.
 *
 * Returns a plain [Boolean] rather than any `:shared:ledger` type — the module edge this use
 * case sits behind is `implementation`, and a domain type surfacing here would leak straight
 * through to `:feature:sources`.
 */
class HasIncomeSourceMovementsUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {
    suspend operator fun invoke(incomeSourceId: String): Boolean =
        ledgerEntryRepository.hasActiveEntriesForIncomeSource(incomeSourceId)
}
