package com.myfinances.categorization.usecase

import com.myfinances.categorization.repository.CategoryRepository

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
    suspend operator fun invoke(categoryId: String) {
        categoryRepository.archive(categoryId)
    }
}
