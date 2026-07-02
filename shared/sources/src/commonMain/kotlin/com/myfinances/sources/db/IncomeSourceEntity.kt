package com.myfinances.sources.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.sources.domain.IncomeSource].
 *
 * [archivedAt] is stored as epoch milliseconds.
 */
@Entity(tableName = "income_sources")
data class IncomeSourceEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "is_separate_context") val isSeparateContext: Boolean,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    val icon: String?,
    val color: String?,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
)
