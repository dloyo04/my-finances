package com.myfinances.categorization.db

import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

/**
 * Room-backed adapter for [CategoryRepository], delegating to [CategoryDao].
 *
 * Archiving is a soft delete: it sets `archivedAt` to the current instant rather than
 * removing the row, so a category's ledger history remains intact after it is archived.
 */
class RoomCategoryRepository(
    private val categoryDao: CategoryDao,
) : CategoryRepository {

    override suspend fun create(category: Category) {
        categoryDao.insert(category.toEntity())
    }

    override suspend fun createAll(categories: List<Category>) {
        categoryDao.insertAll(categories.map { it.toEntity() })
    }

    override suspend fun update(category: Category) {
        categoryDao.update(category.toEntity())
    }

    override suspend fun archive(id: String) {
        val existing = categoryDao.getById(id) ?: return
        categoryDao.update(existing.copy(archivedAt = Clock.System.now().toEpochMilliseconds()))
    }

    override suspend fun getById(id: String): Category? =
        categoryDao.getById(id)?.toDomain()

    override fun getActive(): Flow<List<Category>> =
        categoryDao.getActive().map { categories -> categories.map { it.toDomain() } }

    override fun getAll(): Flow<List<Category>> =
        categoryDao.getAll().map { categories -> categories.map { it.toDomain() } }
}
