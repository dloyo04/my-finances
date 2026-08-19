package com.myfinances.categorization.usecase

import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Rewrites the manual order of one parent's active children.
 *
 * The tree is ordered by hand and the order is saved, so position is data rather than a
 * view preference. Scoped to a single parent because `sortOrder` is only ever compared
 * between siblings — renumbering from one global counter would work equally well on
 * screen and then break the moment a category moved between branches.
 *
 * Archived categories are excluded on both sides: they are drawn on a flat list in their
 * own tab, never in the ordered tree, so a hidden row must not consume a visible position.
 */
class ReorderCategoriesUseCase(
    private val categoryRepository: CategoryRepository,
) {

    sealed class Result {
        /** The siblings now sit in the given order. */
        data object Reordered : Result()

        /**
         * The given ids are not exactly the active children of that parent — one is
         * missing, repeated, or belongs somewhere else.
         */
        data object IncompleteOrder : Result()
    }

    suspend operator fun invoke(parentId: String?, orderedIds: List<String>): Result {
        val siblings = categoryRepository.getAll().first()
            .filter { it.parentId == parentId && it.archivedAt == null }

        // An exact set match, not a size check: a list that repeated one id and dropped
        // another would be the right length and would still leave a category unpositioned.
        if (orderedIds.size != orderedIds.toSet().size) return Result.IncompleteOrder
        if (orderedIds.toSet() != siblings.map { it.id }.toSet()) return Result.IncompleteOrder

        val byId = siblings.associateBy { it.id }
        orderedIds.forEachIndexed { position, id ->
            val sibling = byId.getValue(id)
            if (sibling.sortOrder != position) {
                categoryRepository.update(sibling.copy(sortOrder = position))
            }
        }
        return Result.Reordered
    }
}
