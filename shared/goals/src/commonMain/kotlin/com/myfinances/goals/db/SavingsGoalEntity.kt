package com.myfinances.goals.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.goals.domain.SavingsGoal].
 *
 * Monetary amounts are stored as full-precision strings, restored via
 * `BigDecimal.parseString(...)` in the mapper. [targetDate] and [archivedAt] are ISO-8601
 * date strings.
 */
@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "target_amount") val targetAmount: String,
    @ColumnInfo(name = "target_currency") val targetCurrency: String,
    @ColumnInfo(name = "current_amount") val currentAmount: String,
    @ColumnInfo(name = "target_date") val targetDate: String?,
    @ColumnInfo(name = "account_id") val accountId: String?,
    @ColumnInfo(name = "archived_at") val archivedAt: String?,
)
