package com.myfinances.exchange.usecase

import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.exchange.domain.NoRateAvailableException
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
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
