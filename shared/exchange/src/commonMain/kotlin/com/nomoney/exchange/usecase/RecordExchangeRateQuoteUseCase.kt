package com.nomoney.exchange.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.exchange.domain.ExchangeRateQuote
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.exchange.repository.ExchangeRateSourceRepository
import com.nomoney.money.CurrencyCode
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * Records (or overwrites) a daily quote for a source+pair+date.
 *
 * Same-day re-entry for the same (sourceId, base, quote, date) key overwrites the prior
 * quote — see [ExchangeRateQuoteRepository.upsert].
 */
class RecordExchangeRateQuoteUseCase(
    private val exchangeRateSourceRepository: ExchangeRateSourceRepository,
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
) {

    sealed class Result {
        /** The quote was recorded (or overwrote a same-day prior entry). */
        data class Recorded(val quote: ExchangeRateQuote) : Result()

        /** No exchange rate source exists with the given id. */
        data object SourceNotFound : Result()

        /** The referenced source exists but is archived, so it cannot take new quotes. */
        data object ArchivedSource : Result()

        /**
         * The requested rate/pair is invalid (non-positive rate, or base == quote currency).
         * The domain's `init` block already guards these invariants; this case exists so
         * the use case returns a typed [Result] instead of letting an uncaught
         * [IllegalArgumentException] escape it.
         */
        data object InvalidRate : Result()
    }

    suspend operator fun invoke(
        id: String,
        sourceId: String,
        baseCurrency: CurrencyCode,
        quoteCurrency: CurrencyCode,
        rate: BigDecimal,
        effectiveDate: LocalDate,
        actualSourceId: String? = null,
        verifiedAt: Instant? = null,
    ): Result {
        val source = exchangeRateSourceRepository.getById(sourceId) ?: return Result.SourceNotFound
        if (source.archivedAt != null) return Result.ArchivedSource

        val quote = try {
            ExchangeRateQuote(
                id = id,
                sourceId = sourceId,
                baseCurrency = baseCurrency,
                quoteCurrency = quoteCurrency,
                rate = rate,
                effectiveDate = effectiveDate,
                actualSourceId = actualSourceId,
                verifiedAt = verifiedAt,
            )
        } catch (e: IllegalArgumentException) {
            return Result.InvalidRate
        }

        exchangeRateQuoteRepository.upsert(quote)
        return Result.Recorded(quote)
    }
}
