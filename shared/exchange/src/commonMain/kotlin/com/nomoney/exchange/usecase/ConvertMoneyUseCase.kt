package com.nomoney.exchange.usecase

import com.nomoney.exchange.domain.ExchangeRateService
import com.nomoney.exchange.domain.NoRateAvailableException
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * Thin use case wrapping [ExchangeRateService.convert].
 *
 * Collects the current quote list from [ExchangeRateQuoteRepository] and feeds it to the
 * pure [ExchangeRateService], which performs no I/O itself.
 */
class ConvertMoneyUseCase(
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
    private val exchangeRateService: ExchangeRateService,
) {

    sealed class Result {
        /** The conversion succeeded. */
        data class Converted(val money: Money) : Result()

        /** No exchange rate quote is available for the requested source/pair on or before the date. */
        data object NoRateAvailable : Result()
    }

    suspend operator fun invoke(
        money: Money,
        toCurrency: CurrencyCode,
        sourceId: String,
        onDate: LocalDate,
    ): Result {
        val quotes = exchangeRateQuoteRepository.getAllQuotes().first()

        return try {
            val converted = exchangeRateService.convert(quotes, money, toCurrency, sourceId, onDate)
            Result.Converted(converted)
        } catch (e: NoRateAvailableException) {
            Result.NoRateAvailable
        }
    }
}
