package com.myfinances.categorization.usecase

import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Archives (soft-deletes) a category.
 *
 * Archiving a parent does not cascade to its children: they remain in place and keep
 * pointing at the archived parent, so ledger history that references them stays intact.
 *
 * System-default categories cannot be archived at all. The rule lives here rather than
 * in the screen that draws the padlock because a rule enforced only where it is drawn is
 * a rule any other caller can walk past — and the seeded tree is what the rest of the
 * product assumes is always present.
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

        /** The category belongs to the seeded system tree, which is permanent. */
        data object CannotArchiveSystemCategory : Result()
    }

    suspend operator fun invoke(categoryId: String): Result {
        val category = categoryRepository.getById(categoryId) ?: return Result.CategoryNotFound

        // Checked before the last-active rule so a lone system category reports the
        // restriction that is actually permanent. Both rules would refuse it, but they
        // say different things: one never resolves, the other resolves as soon as a
        // second category exists.
        if (category.isSystemDefault) return Result.CannotArchiveSystemCategory

        val active = categoryRepository.getActive().first()
        val activeOfSameKind = active.filter { it.kind == category.kind }
        if (activeOfSameKind.size <= 1 && activeOfSameKind.any { it.id == categoryId }) {
            return Result.CannotArchiveLastActiveCategoryOfKind
        }
        categoryRepository.archive(categoryId)
        return Result.Archived
    }
}
