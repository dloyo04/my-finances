package com.myfinances.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.Money
import kotlin.time.Instant

/**
 * Input for [EditTransferUseCase].
 *
 * No account ids, no posting ids, no currency — all are fixed, read off the existing
 * entry (accounts on a transfer cannot change under an edit). [sourceAmount] is the
 * positive amount debited from the source account, in the source leg's own currency.
 * [destinationAmount] is only consulted when the amount actually changed and the legs'
 * currencies differ; otherwise a stored cross-currency destination amount is kept frozen.
 */
data class EditTransferRequest(
    val entryId: String,
    val sourceAmount: Money,
    val destinationAmount: Money? = null,
    val rate: BigDecimal? = null,
    val occurredAt: Instant,
    val payee: String? = null,
    val note: String? = null,
)

/** Outcome of [EditTransferUseCase]. */
sealed class EditTransferResult {
    /** The transfer entry (both postings) was persisted. */
    data object Updated : EditTransferResult()

    /** No entry with the given id exists. */
    data object NotFound : EditTransferResult()

    /** The stored entry is not a transfer (this also covers ADJUSTMENT). */
    data object NotATransfer : EditTransferResult()

    /** The stored entry is archived (soft-deleted) and cannot be edited. */
    data object CannotEditArchivedEntry : EditTransferResult()

    /** The source amount must be strictly positive. */
    data object InvalidAmount : EditTransferResult()

    /** A cross-currency amount change was requested without a rate or an explicit destination amount. */
    data object MissingConversionInfo : EditTransferResult()
}

/**
 * Updates an existing transfer entry's amount, date, payee, and note in place.
 *
 * Accounts and posting ids are copied from the existing postings, never taken from the
 * request — legs are identified by sign (the negative leg is the source, the positive
 * leg is the destination), not by list order, since Room guarantees no posting row order.
 *
 * FX is only re-resolved when the source amount actually changed cross-currency: an
 * unchanged source amount keeps the stored destination amount verbatim (rates are frozen
 * per transaction — no retroactive recalculation of an edit that only touched a note).
 */
class EditTransferUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {
    suspend operator fun invoke(request: EditTransferRequest): EditTransferResult {
        val existing = ledgerEntryRepository.getById(request.entryId) ?: return EditTransferResult.NotFound
        if (existing.entryType != EntryType.TRANSFER) {
            return EditTransferResult.NotATransfer
        }
        if (existing.archivedAt != null) {
            return EditTransferResult.CannotEditArchivedEntry
        }
        if (request.sourceAmount.amount.compareTo(BigDecimal.ZERO) <= 0) {
            return EditTransferResult.InvalidAmount
        }

        val debit = existing.postings.minBy { it.amount }
        val credit = existing.postings.maxBy { it.amount }

        val destinationAmount = when {
            request.sourceAmount.currency == credit.currency ->
                Money(request.sourceAmount.amount, credit.currency)

            request.sourceAmount.amount.abs().compareTo(debit.amount.abs()) == 0 ->
                Money(credit.amount, credit.currency)

            else -> request.destinationAmount
                ?: request.rate?.let { rate -> request.sourceAmount.multiplyByRate(rate) }
                ?: return EditTransferResult.MissingConversionInfo
        }

        val updated = existing.copy(
            postings = listOf(
                debit.copy(amount = request.sourceAmount.amount.negate()),
                credit.copy(amount = destinationAmount.amount),
            ),
            occurredAt = request.occurredAt,
            payee = request.payee,
            note = request.note,
            reconciliationStatus = ReconciliationStatus.UNRECONCILED,
        )
        ledgerEntryRepository.update(updated)
        return EditTransferResult.Updated
    }
}
