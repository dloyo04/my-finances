package com.myfinances.categorization.usecase

import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Archives (soft-deletes) a category.
 *
 * Archiving a parent does not cascade to its children: they remain in place and keep
 * pointing at the archived parent, so ledger history that references them stays intact.
 * System-default categories may be archived like any other category.
 */
class ArchiveCategoryUseCase(
    private val categoryRepository: CategoryRepository,
) {

    sealed class Result {
        /** The category was archived. */
        data object Archived : Result()

        /** No category exists with the given id. */
        data object CategoryNotFound : Result()

        /** The category is the last remaining active category of its kind and cannot be archived. */
        data object CannotArchiveLastActiveCategoryOfKind : Result()
    }

    suspend operator fun invoke(categoryId: String): Result {
        val category = categoryRepository.getById(categoryId) ?: return Result.CategoryNotFound
        val active = categoryRepository.getActive().first()
        val activeOfSameKind = active.filter { it.kind == category.kind }
        if (activeOfSameKind.size <= 1 && activeOfSameKind.any { it.id == categoryId }) {
            return Result.CannotArchiveLastActiveCategoryOfKind
        }
        categoryRepository.archive(categoryId)
        return Result.Archived
    }
}
