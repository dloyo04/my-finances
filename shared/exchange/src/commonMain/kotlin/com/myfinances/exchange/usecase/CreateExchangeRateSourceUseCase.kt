package com.myfinances.exchange.usecase

import com.myfinances.exchange.domain.ExchangeRateSource
import com.myfinances.exchange.repository.ExchangeRateSourceRepository

/**
 * Creates a new exchange rate source after validating its name is non-blank.
 *
 * Exchange rate source names are not required to be unique — like income sources, this
 * dimension has no uniqueness invariant in the spec.
 */
class CreateExchangeRateSourceUseCase(
    private val exchangeRateSourceRepository: ExchangeRateSourceRepository,
) {

    sealed class Result {
        /** The exchange rate source was created. */
        data class Created(val source: ExchangeRateSource) : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()
    }

    suspend operator fun invoke(
        id: String,
        name: String,
        note: String? = null,
    ): Result {
        if (name.isBlank()) return Result.BlankName

        val source = ExchangeRateSource(id = id, name = name, note = note)
        exchangeRateSourceRepository.create(source)
        return Result.Created(source)
    }
}
