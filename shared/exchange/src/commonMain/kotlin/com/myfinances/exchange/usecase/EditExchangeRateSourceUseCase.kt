package com.myfinances.exchange.usecase

import com.myfinances.exchange.repository.ExchangeRateSourceRepository

/** Renames and/or edits the note of an existing exchange rate source. */
class EditExchangeRateSourceUseCase(
    private val exchangeRateSourceRepository: ExchangeRateSourceRepository,
) {

    sealed class Result {
        /** The exchange rate source was updated. */
        data object Updated : Result()

        /** No exchange rate source exists with the given id. */
        data object SourceNotFound : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()
    }

    suspend operator fun invoke(
        sourceId: String,
        name: String,
        note: String? = null,
    ): Result {
        val existing = exchangeRateSourceRepository.getById(sourceId) ?: return Result.SourceNotFound
        if (name.isBlank()) return Result.BlankName

        exchangeRateSourceRepository.update(existing.copy(name = name, note = note))
        return Result.Updated
    }
}
