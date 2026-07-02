package com.myfinances.categorization.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [CategoryEntity].
 *
 * [getAll] and [getActive] return a [Flow] so category-list screens update reactively;
 * callers that only need a one-shot snapshot collect the current value with `.first()`.
 */
@Dao
interface CategoryDao {

    @Insert
    suspend fun insert(category: CategoryEntity)

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: String): CategoryEntity?

    @Query("SELECT * FROM categories")
    fun getAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE archived_at IS NULL")
    fun getActive(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE parent_id = :parentId")
    fun getChildren(parentId: String): Flow<List<CategoryEntity>>
}
