package com.myfinances.sources.usecase

import com.myfinances.sources.repository.IncomeSourceRepository

/**
 * Renames an existing income source and/or toggles its [com.myfinances.sources.domain.IncomeSource.isSeparateContext]
 * flag and restyles it (icon/color).
 */
class EditIncomeSourceUseCase(
    private val incomeSourceRepository: IncomeSourceRepository,
) {

    sealed class Result {
        /** The income source was updated. */
        data object Updated : Result()

        /** No income source exists with the given id. */
        data object IncomeSourceNotFound : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()
    }

    suspend operator fun invoke(
        incomeSourceId: String,
        name: String,
        isSeparateContext: Boolean,
        icon: String? = null,
        color: String? = null,
    ): Result {
        val existing = incomeSourceRepository.getById(incomeSourceId) ?: return Result.IncomeSourceNotFound
        if (name.isBlank()) return Result.BlankName

        incomeSourceRepository.update(
            existing.copy(
                name = name,
                isSeparateContext = isSeparateContext,
                icon = icon,
                color = color,
            ),
        )
        return Result.Updated
    }
}
