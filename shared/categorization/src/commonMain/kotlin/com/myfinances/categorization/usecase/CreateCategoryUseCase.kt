package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.domain.CategoryTreeResult
import com.myfinances.categorization.domain.CategoryTreeService
import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Creates a new category after validating it against the current tree's invariants
 * (max depth, unique sibling name, parent existence).
 */
class CreateCategoryUseCase(
    private val categoryRepository: CategoryRepository,
    private val categoryTreeService: CategoryTreeService,
) {

    sealed class Result {
        /** The category was created. */
        data class Created(val category: Category) : Result()

        /** A non-archived sibling already uses this name. */
        data object DuplicateSiblingName : Result()

        /** The proposed parent is already at the deepest allowed level. */
        data object MaxDepthExceeded : Result()

        /** The referenced parent does not exist. */
        data object ParentNotFound : Result()

        /** The proposed name is blank (empty or whitespace only). */
        data object BlankName : Result()

        /** The referenced parent exists but is archived, so it cannot take new children. */
        data object ArchivedParent : Result()

        /** The category ID starts with a reserved system prefix. */
        data object ReservedIdPrefix : Result()
    }

    /**
     * [icon] and [color] are opaque keys, not rendered values — the domain has no
     * opinion about which glyphs or swatches exist, and resolving an unknown key is
     * the drawing layer's problem. Keeping them as plain strings is what lets the
     * palette change without a migration.
     */
    suspend operator fun invoke(
        id: String,
        name: String,
        parentId: String?,
        kind: CategoryKind,
        icon: String? = null,
        color: String? = null,
    ): Result {
        if (id.startsWith("cat-")) {
            return Result.ReservedIdPrefix
        }
        val existing = categoryRepository.getAll().first()

        return when (categoryTreeService.validateCreate(existing, name, parentId)) {
            CategoryTreeResult.Valid -> {
                val category = Category(
                    id = id,
                    name = name,
                    parentId = parentId,
                    kind = kind,
                    icon = icon,
                    color = color,
                )
                categoryRepository.create(category)
                Result.Created(category)
            }
            CategoryTreeResult.DuplicateSiblingName -> Result.DuplicateSiblingName
            CategoryTreeResult.MaxDepthExceeded -> Result.MaxDepthExceeded
            CategoryTreeResult.ParentNotFound -> Result.ParentNotFound
            CategoryTreeResult.BlankName -> Result.BlankName
            CategoryTreeResult.ArchivedParent -> Result.ArchivedParent
            // validateCreate only reports cycles on a move; a create can never produce one
            CategoryTreeResult.CyclicParent -> error("validateCreate never returns CyclicParent")
        }
    }
}
