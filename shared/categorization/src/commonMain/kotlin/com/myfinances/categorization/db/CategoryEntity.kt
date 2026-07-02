package com.myfinances.categorization.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.categorization.domain.Category].
 *
 * [archivedAt] is stored as epoch milliseconds. The index on [parentId] supports looking up
 * a category's children without scanning the whole table.
 */
@Entity(
    tableName = "categories",
    indices = [Index(value = ["parent_id"])],
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "parent_id") val parentId: String?,
    val kind: String,
    @ColumnInfo(name = "is_system_default") val isSystemDefault: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    val icon: String?,
    val color: String?,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
)
