package com.nomoney.reporting.usecase

import com.nomoney.exchange.domain.DatedCrossRate
import com.nomoney.exchange.domain.DefaultExchangeRateSources
import com.nomoney.exchange.domain.ExchangeRateService
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.money.CurrencyCode
import kotlinx.coroutines.flow.first

/**
 * I/O wrapper around [ExchangeRateService.latestCrossRate]: fetches the stored quotes, then
 * delegates to the pure lookup. Same fetch-then-delegate shape as [CalculateNetWorthUseCase],
 * and the reason this lives in reporting rather than in the form: exchange's persistence port
 * is only ever read here, and quotes reach the pure service as plain inputs.
 *
 * Answers "what is the latest official rate between these two currencies", whichever way round
 * the source stored it. `null` means no official source has ever published the pair (a
 * stablecoin pair, for instance); the caller must ask the user for a rate, never assume one.
 */
class GetOfficialCrossRateUseCase(
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
    private val exchangeRateService: ExchangeRateService = ExchangeRateService(),
) {

    suspend operator fun invoke(a: CurrencyCode, b: CurrencyCode): DatedCrossRate? {
        val quotes = exchangeRateQuoteRepository.getAllQuotes().first()

        return exchangeRateService.latestCrossRate(
            quotes = quotes,
            sourceIds = DefaultExchangeRateSources.OFFICIAL_IDS,
            a = a,
            b = b,
        )
    }
}
