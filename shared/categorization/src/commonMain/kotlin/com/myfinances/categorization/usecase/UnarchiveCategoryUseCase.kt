package com.myfinances.categorization.usecase

import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Restores an archived category, putting it back in the active tree.
 *
 * Deliberately NOT the plain inverse of archiving. Time passes while a category sits
 * archived, and the tree it is returning to is not the one it left: its parent may have
 * been archived in the meantime, and its name may have been taken by a new sibling.
 * Both are re-checked here, so restoring can never seat a category somewhere the active
 * tree refuses to draw or would draw twice.
 */
class UnarchiveCategoryUseCase(
    private val categoryRepository: CategoryRepository,
) {

    sealed class Result {
        /** The category is active. */
        data object Restored : Result()

        /** No category exists with the given id. */
        data object CategoryNotFound : Result()

        /** The category's parent is still archived, so there is nowhere active to restore it to. */
        data object ParentStillArchived : Result()

        /** An active sibling took this name while the category was archived. */
        data object DuplicateSiblingName : Result()
    }

    suspend operator fun invoke(categoryId: String): Result {
        val all = categoryRepository.getAll().first()
        val category = all.find { it.id == categoryId } ?: return Result.CategoryNotFound

        val parent = category.parentId?.let { parentId -> all.find { it.id == parentId } }
        if (parent != null && parent.archivedAt != null) return Result.ParentStillArchived

        val normalized = category.name.trim().lowercase()
        val nameTaken = all.any { candidate ->
            candidate.id != categoryId &&
                candidate.parentId == category.parentId &&
                candidate.archivedAt == null &&
                candidate.name.trim().lowercase() == normalized
        }
        if (nameTaken) return Result.DuplicateSiblingName

        // Already-active categories fall through to here and are written back unchanged
        // rather than reported as an error: the caller asked for the category to end up
        // active, and it is.
        if (category.archivedAt != null) {
            categoryRepository.update(category.copy(archivedAt = null))
        }
        return Result.Restored
    }
}
