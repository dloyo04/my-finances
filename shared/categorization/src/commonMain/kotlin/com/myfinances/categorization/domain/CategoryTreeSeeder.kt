package com.myfinances.categorization.domain

import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.first

/**
 * Populates a fresh install with [DefaultCategoryTree.categories].
 *
 * Idempotent: if any category already exists, seeding is skipped entirely so re-running
 * it (e.g. on every app start) never duplicates the default tree. The whole tree is written
 * through [CategoryRepository.createAll] in a single atomic insert, so a process death
 * mid-seed can never leave a partial tree that the emptiness check would then treat as
 * "already seeded".
 */
class CategoryTreeSeeder(
    private val categoryRepository: CategoryRepository,
) {
    suspend fun seedIfEmpty() {
        val existing = categoryRepository.getAll().first()
        if (existing.isNotEmpty()) return

        categoryRepository.createAll(DefaultCategoryTree.categories())
    }
}
