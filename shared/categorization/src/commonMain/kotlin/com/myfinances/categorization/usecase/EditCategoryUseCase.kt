package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.domain.CategoryTreeResult
import com.myfinances.categorization.domain.CategoryTreeService
import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Renames and/or reparents an existing category, re-validating the move against the
 * current tree's invariants (no cycle, max depth, unique sibling name).
 */
class EditCategoryUseCase(
    private val categoryRepository: CategoryRepository,
    private val categoryTreeService: CategoryTreeService,
) {

    sealed class Result {
        /** The category was updated. */
        data object Updated : Result()

        /** No category exists with the given id. */
        data object CategoryNotFound : Result()

        /** A non-archived sibling already uses this name. */
        data object DuplicateSiblingName : Result()

        /** The proposed parent is already at the deepest allowed level. */
        data object MaxDepthExceeded : Result()

        /** The proposed parent does not exist. */
        data object ParentNotFound : Result()

        /** The move would make the category its own ancestor. */
        data object CyclicParent : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()

        /** The proposed parent exists but is archived, so it cannot take the category. */
        data object ArchivedParent : Result()

        /** The category belongs to the seeded system tree, whose names are fixed. */
        data object CannotRenameSystemCategory : Result()

        /** The category belongs to the seeded system tree, whose shape is fixed. */
        data object CannotReparentSystemCategory : Result()
    }

    /**
     * A system category may be restyled but never renamed or reparented, so [icon] and
     * [color] are the only fields its edit screen can actually change.
     *
     * Both are null-means-unchanged rather than null-means-clear. Every caller that
     * only renames or reparents leaves them out, and the opposite reading would strip a
     * category's appearance as a side effect of an unrelated edit.
     */
    suspend operator fun invoke(
        categoryId: String,
        name: String,
        parentId: String?,
        kind: CategoryKind? = null,
        icon: String? = null,
        color: String? = null,
    ): Result {
        val existing = categoryRepository.getAll().first()
        val category = existing.find { it.id == categoryId } ?: return Result.CategoryNotFound

        // Compared against the CURRENT values rather than checked for presence: the edit
        // screen submits every field on save, including the ones it drew as locked, so a
        // system category resubmitting its own name is a restyle, not a rename.
        if (category.isSystemDefault) {
            if (name != category.name) return Result.CannotRenameSystemCategory
            if (parentId != category.parentId) return Result.CannotReparentSystemCategory
        }

        val validation = if (parentId == category.parentId) {
            // renaming in place: only the unique-sibling-name rule applies, not the
            // move-specific cycle/depth checks
            categoryTreeService.validateCreate(
                existing = existing.filterNot { it.id == categoryId },
                name = name,
                parentId = parentId,
            )
        } else {
            // reparenting: validate the destination against the NEW name too, so a
            // simultaneous rename+reparent cannot slip a colliding name past the check
            categoryTreeService.validateMove(
                existing = existing,
                categoryId = categoryId,
                newParentId = parentId,
                name = name,
            )
        }

        return when (validation) {
            CategoryTreeResult.Valid -> {
                categoryRepository.update(
                    category.copy(
                        name = name,
                        parentId = parentId,
                        kind = kind ?: category.kind,
                        icon = icon ?: category.icon,
                        color = color ?: category.color,
                    )
                )
                Result.Updated
            }
            CategoryTreeResult.DuplicateSiblingName -> Result.DuplicateSiblingName
            CategoryTreeResult.MaxDepthExceeded -> Result.MaxDepthExceeded
            CategoryTreeResult.ParentNotFound -> Result.ParentNotFound
            CategoryTreeResult.CyclicParent -> Result.CyclicParent
            CategoryTreeResult.BlankName -> Result.BlankName
            CategoryTreeResult.ArchivedParent -> Result.ArchivedParent
        }
    }
}
