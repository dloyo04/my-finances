package com.myfinances.categorization.domain

import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Populates a fresh install with [DefaultCategoryTree.categories].
 *
 * Idempotent: if any category already exists, seeding is skipped entirely so re-running
 * it (e.g. on every app start) never duplicates the default tree.
 */
class CategoryTreeSeeder(
    private val categoryRepository: CategoryRepository,
) {
    suspend fun seedIfEmpty() {
        val existing = categoryRepository.getAll().first()
        if (existing.isNotEmpty()) return

        DefaultCategoryTree.categories().forEach { category ->
            categoryRepository.create(category)
        }
    }
}
