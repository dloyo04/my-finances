package com.myfinances.recurring.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.recurring.domain.RecurringTemplate].
 *
 * [amount] is stored as a full-precision string and restored via `BigDecimal.parseString(...)`
 * in the mapper — never rounded. [startDate] / [endDate] / [lastOccurrence] / [nextOccurrence]
 * are stored as ISO-8601 date strings (`LocalDate.toString()` / `LocalDate.parse(...)`).
 * [createdAt] / [updatedAt] are stored as epoch milliseconds.
 */
@Entity(tableName = "recurring_templates")
data class RecurringTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    @ColumnInfo(name = "amount") val amount: String,
    @ColumnInfo(name = "currency") val currency: String,
    @ColumnInfo(name = "source_id") val sourceId: String?,
    @ColumnInfo(name = "destination_id") val destinationId: String?,
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String?,
    val frequency: String,
    @ColumnInfo(name = "last_occurrence") val lastOccurrence: String?,
    @ColumnInfo(name = "next_occurrence") val nextOccurrence: String?,
    val status: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
