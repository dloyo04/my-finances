package com.myfinances.exchange.usecase

import com.myfinances.exchange.repository.ExchangeRateSourceRepository

/**
 * Archives (soft-deletes) an exchange rate source.
 *
 * Quote history recorded against an archived source keeps its historical reference
 * intact — archiving only removes the source from active selection lists.
 */
class ArchiveExchangeRateSourceUseCase(
    private val exchangeRateSourceRepository: ExchangeRateSourceRepository,
) {

    sealed class Result {
        /** The exchange rate source was archived. */
        data object Archived : Result()

        /** No exchange rate source exists with the given id. */
        data object SourceNotFound : Result()
    }

    suspend operator fun invoke(sourceId: String): Result {
        exchangeRateSourceRepository.getById(sourceId) ?: return Result.SourceNotFound
        exchangeRateSourceRepository.archive(sourceId)
        return Result.Archived
    }
}
