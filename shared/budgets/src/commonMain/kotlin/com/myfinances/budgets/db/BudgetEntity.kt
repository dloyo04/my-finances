package com.myfinances.budgets.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.budgets.domain.Budget].
 *
 * [limitAmount] is stored as a full-precision string and restored via
 * `BigDecimal.parseString(...)` in the mapper — never rounded or truncated. [month] is
 * stored as an ISO-8601 date string (always the first day of the month).
 *
 * The unique index on ([categoryId], [month]) enforces "at most one budget per category
 * per month" at the DATABASE level — this is the non-negotiable requirement from the v1.1
 * delta spec, meant to prevent two concurrent creates from both succeeding. No
 * `onConflict` strategy is declared on the DAO's insert, so a collision throws a
 * `SQLiteConstraintException` instead of silently replacing or duplicating a row.
 */
@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["category_id", "month"], unique = true),
    ],
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val month: String,
    @ColumnInfo(name = "limit_amount") val limitAmount: String,
    @ColumnInfo(name = "limit_currency") val limitCurrency: String,
)
