package com.myfinances.categorization.usecase

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.Clock

/**
 * In-memory fake of [CategoryRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeCategoryRepository(
    initialCategories: List<Category> = emptyList(),
) : CategoryRepository {

    private val categories = linkedMapOf<String, Category>().apply {
        initialCategories.forEach { put(it.id, it) }
    }

    override suspend fun create(category: Category) {
        categories[category.id] = category
    }

    override suspend fun createAll(categories: List<Category>) {
        categories.forEach { this.categories[it.id] = it }
    }

    override suspend fun update(category: Category) {
        categories[category.id] = category
    }

    override suspend fun archive(id: String) {
        val existing = categories[id] ?: return
        categories[id] = existing.copy(archivedAt = Clock.System.now())
    }

    override suspend fun getById(id: String): Category? = categories[id]

    override fun getActive(): Flow<List<Category>> =
        flowOf(categories.values.filter { it.archivedAt == null })

    override fun getAll(): Flow<List<Category>> = flowOf(categories.values.toList())
}
