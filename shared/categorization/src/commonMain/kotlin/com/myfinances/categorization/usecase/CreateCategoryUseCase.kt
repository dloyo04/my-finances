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
    }

    suspend operator fun invoke(
        id: String,
        name: String,
        parentId: String?,
        kind: CategoryKind,
    ): Result {
        val existing = categoryRepository.getAll().first()

        return when (categoryTreeService.validateCreate(existing, name, parentId)) {
            CategoryTreeResult.Valid -> {
                val category = Category(id = id, name = name, parentId = parentId, kind = kind)
                categoryRepository.create(category)
                Result.Created(category)
            }
            CategoryTreeResult.DuplicateSiblingName -> Result.DuplicateSiblingName
            CategoryTreeResult.MaxDepthExceeded -> Result.MaxDepthExceeded
            CategoryTreeResult.ParentNotFound -> Result.ParentNotFound
            CategoryTreeResult.CyclicParent -> Result.ParentNotFound
        }
    }
}
