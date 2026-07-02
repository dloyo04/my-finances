package com.myfinances.categorization.repository

import com.myfinances.categorization.domain.Category
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [Category] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomCategoryRepository`) implements it in the data layer.
 */
interface CategoryRepository {

    /** Persists a new category. */
    suspend fun create(category: Category)

    /** Persists multiple categories atomically — all rows are inserted or none are. */
    suspend fun createAll(categories: List<Category>)

    /** Persists changes to an existing category (rename, reparent, reorder, restyle). */
    suspend fun update(category: Category)

    /** Marks the category identified by [id] as archived (soft delete). */
    suspend fun archive(id: String)

    /** Returns the category identified by [id], or null if none exists. */
    suspend fun getById(id: String): Category?

    /** Reactive stream of every category that has not been archived. */
    fun getActive(): Flow<List<Category>>

    /** Reactive stream of every category, including archived ones. */
    fun getAll(): Flow<List<Category>>
}
