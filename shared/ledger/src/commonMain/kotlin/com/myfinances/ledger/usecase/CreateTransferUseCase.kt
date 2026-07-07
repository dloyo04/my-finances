package com.myfinances.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant

/**
 * Input for [CreateTransferUseCase].
 *
 * [sourceAmount] is the positive amount debited from the source account, in the source
 * account's own currency. When [destinationCurrency] differs from [sourceAmount]'s
 * currency, the caller must supply either [destinationAmount] (an explicit amount typed
 * by the user) or [rate] (a conversion rate applied to [sourceAmount]) — never both are
 * required, but at least one must be present.
 */
data class TransferRequest(
    val id: String,
    val sourceAccountId: String,
    val destinationAccountId: String,
    val sourceAmount: Money,
    val destinationCurrency: CurrencyCode,
    val destinationAmount: Money? = null,
    val rate: BigDecimal? = null,
    val occurredAt: Instant,
    val recordedAt: Instant = occurredAt,
    val payee: String? = null,
    val note: String? = null,
    val incomeSourceId: String? = null,
    val sourcePostingId: String,
    val destinationPostingId: String,
)

/** Outcome of [CreateTransferUseCase]. */
sealed class CreateTransferResult {
    /** The transfer entry (with both postings) was persisted. */
    data class Created(val entry: LedgerEntry) : CreateTransferResult()

    /** Source and destination accounts are the same account. */
    data object SameAccount : CreateTransferResult()

    /** A cross-currency transfer was requested without a rate or an explicit destination amount. */
    data object MissingConversionInfo : CreateTransferResult()

    /** The transfer amount must be strictly positive. */
    data object InvalidAmount : CreateTransferResult()
}

/**
 * Creates a transfer between two accounts as a single [LedgerEntry] with exactly two
 * postings, written atomically by the repository.
 *
 * Same-currency transfers mirror the source amount on the destination leg. Cross-currency
 * transfers require either an explicit destination amount or a conversion rate to derive
 * one; self-transfers (source == destination) are rejected.
 */
class CreateTransferUseCase(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {
    suspend operator fun invoke(request: TransferRequest): CreateTransferResult {
        if (request.sourceAmount.amount.compareTo(BigDecimal.ZERO) <= 0) {
            return CreateTransferResult.InvalidAmount
        }

        if (request.sourceAccountId == request.destinationAccountId) {
            return CreateTransferResult.SameAccount
        }

        val destinationAmount = resolveDestinationAmount(request) ?: return CreateTransferResult.MissingConversionInfo

        val entry = LedgerEntry(
            id = request.id,
            entryType = EntryType.TRANSFER,
            postings = listOf(
                Posting(
                    id = request.sourcePostingId,
                    ledgerEntryId = request.id,
                    accountId = request.sourceAccountId,
                    amount = request.sourceAmount.amount.negate(),
                    currency = request.sourceAmount.currency,
                ),
                Posting(
                    id = request.destinationPostingId,
                    ledgerEntryId = request.id,
                    accountId = request.destinationAccountId,
                    amount = destinationAmount.amount,
                    currency = destinationAmount.currency,
                ),
            ),
            occurredAt = request.occurredAt,
            recordedAt = request.recordedAt,
            payee = request.payee,
            note = request.note,
            incomeSourceId = request.incomeSourceId,
        )

        ledgerEntryRepository.saveEntry(entry)
        return CreateTransferResult.Created(entry)
    }

    private fun resolveDestinationAmount(request: TransferRequest): Money? {
        val sameCurrency = request.sourceAmount.currency == request.destinationCurrency
        return when {
            sameCurrency -> Money(request.sourceAmount.amount, request.destinationCurrency)
            request.destinationAmount != null -> request.destinationAmount
            request.rate != null -> Money(
                request.sourceAmount.multiplyByRate(request.rate).amount,
                request.destinationCurrency,
            )
            else -> null
        }
    }
}
