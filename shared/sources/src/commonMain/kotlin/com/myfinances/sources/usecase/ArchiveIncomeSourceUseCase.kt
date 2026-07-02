package com.myfinances.sources.usecase

import com.myfinances.sources.repository.IncomeSourceRepository

/**
 * Archives (soft-deletes) an income source.
 *
 * Ledger entries tagged with an archived income source keep their historical reference
 * intact — archiving only removes the source from active selection lists.
 */
class ArchiveIncomeSourceUseCase(
    private val incomeSourceRepository: IncomeSourceRepository,
) {

    sealed class Result {
        /** The income source was archived. */
        data object Archived : Result()

        /** No income source exists with the given id. */
        data object IncomeSourceNotFound : Result()
    }

    suspend operator fun invoke(incomeSourceId: String): Result {
        incomeSourceRepository.getById(incomeSourceId) ?: return Result.IncomeSourceNotFound
        incomeSourceRepository.archive(incomeSourceId)
        return Result.Archived
    }
}
