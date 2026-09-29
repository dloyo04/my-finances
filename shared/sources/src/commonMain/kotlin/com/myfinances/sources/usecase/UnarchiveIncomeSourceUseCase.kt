package com.myfinances.sources.usecase

import com.myfinances.sources.repository.IncomeSourceRepository

/**
 * Restores a previously archived income source.
 *
 * Expressible with what the port already offers — [IncomeSourceRepository]
 * has [IncomeSourceRepository.getById] and [IncomeSourceRepository.update],
 * so this reads the record and writes it back with `archivedAt` cleared,
 * rather than widening the port with a new method for one field flip.
 */
class UnarchiveIncomeSourceUseCase(
    private val incomeSourceRepository: IncomeSourceRepository,
) {

    sealed class Result {
        /** The income source was restored to active. */
        data object Unarchived : Result()

        /** No income source exists with the given id. */
        data object IncomeSourceNotFound : Result()
    }

    suspend operator fun invoke(incomeSourceId: String): Result {
        val existing = incomeSourceRepository.getById(incomeSourceId)
            ?: return Result.IncomeSourceNotFound
        incomeSourceRepository.update(existing.copy(archivedAt = null))
        return Result.Unarchived
    }
}
