package com.myfinances.sources.usecase

import com.myfinances.sources.domain.IncomeSource
import com.myfinances.sources.repository.IncomeSourceRepository

/**
 * Creates a new income source after validating its name is non-blank.
 *
 * Income source names are not required to be unique — unlike sibling categories, the
 * design does not impose a uniqueness invariant on this dimension. (Follow-up: add a
 * uniqueness check later if product requirements call for it.)
 */
class CreateIncomeSourceUseCase(
    private val incomeSourceRepository: IncomeSourceRepository,
) {

    sealed class Result {
        /** The income source was created. */
        data class Created(val source: IncomeSource) : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()
    }

    suspend operator fun invoke(
        id: String,
        name: String,
        isSeparateContext: Boolean = false,
        sortOrder: Int = 0,
        icon: String? = null,
        color: String? = null,
    ): Result {
        if (name.isBlank()) return Result.BlankName

        val source = IncomeSource(
            id = id,
            name = name,
            isSeparateContext = isSeparateContext,
            sortOrder = sortOrder,
            icon = icon,
            color = color,
        )
        incomeSourceRepository.create(source)
        return Result.Created(source)
    }
}
