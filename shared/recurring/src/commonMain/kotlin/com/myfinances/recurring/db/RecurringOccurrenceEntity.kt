package com.myfinances.recurring.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.recurring.domain.RecurringOccurrence].
 *
 * [scheduledDate] is stored as an ISO-8601 date string.
 */
@Entity(tableName = "recurring_occurrences")
data class RecurringOccurrenceEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "template_id") val templateId: String,
    @ColumnInfo(name = "scheduled_date") val scheduledDate: String,
    val status: String,
    @ColumnInfo(name = "generated_entry_id") val generatedEntryId: String?,
    val notes: String?,
)
