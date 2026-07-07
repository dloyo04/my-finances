package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Pure domain service: computes reconciliation results and constructs the
 * adjustment [LedgerEntry] + [Posting] for the caller to persist (R6, R-REC-01..09).
 *
 * This service has NO I/O. It does not persist anything.
 *
 * Algorithm (R6):
 *   drift = realBalance − derivedBalance
 *   if drift == 0  → [ReconciliationResult.NoAdjustmentNeeded]
 *   if drift != 0  → [ReconciliationResult.AdjustmentEntry] with a
 *                    signed posting of +drift on the account.
 *
 * Post-condition: applying the returned posting to the existing postings
 * and recalculating via [BalanceService] produces exactly [realBalance] (R-REC-07).
 */
class ReconciliationService(
    private val balanceService: BalanceService = BalanceService(),
) {

    /**
     * Reconciles an account against its stated real balance.
     *
     * @param account         The account being reconciled.
     * @param realBalance     The balance the owner physically verified.
     * @param derivedBalance  The balance computed from [BalanceService.calculateBalance].
     * @param at              Timestamp to stamp on the adjustment entry (defaults to now).
     * @return                [ReconciliationResult] — never null.
     */
    @OptIn(ExperimentalUuidApi::class)
    fun reconcile(
        account: Account,
        realBalance: Money,
        derivedBalance: Money,
        at: Instant,
        idFactory: () -> String = { Uuid.random().toString() },
    ): ReconciliationResult {
        val drift = realBalance.amount.subtract(derivedBalance.amount)

        if (drift.compareTo(BigDecimal.ZERO) == 0) {
            return ReconciliationResult.NoAdjustmentNeeded
        }

        val driftMoney = Money(drift, account.currency)
        val entryId = idFactory()
        val postingId = idFactory()

        val posting = Posting(
            id = postingId,
            ledgerEntryId = entryId,
            accountId = account.id,
            amount = drift,
            currency = account.currency,
        )

        val entry = LedgerEntry(
            id = entryId,
            entryType = EntryType.ADJUSTMENT,
            postings = listOf(posting),
            occurredAt = at,
            recordedAt = at,
            categoryId = null,     // R-TXN-07: adjustments never have a category
            sourceOfEntry = SourceOfEntry.ADJUSTMENT,
        )

        return ReconciliationResult.AdjustmentEntry(
            drift = driftMoney,
            entry = entry,
            posting = posting,
        )
    }
}
