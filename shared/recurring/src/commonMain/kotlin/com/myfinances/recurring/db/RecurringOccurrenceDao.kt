package com.myfinances.recurring.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Room data access object for [RecurringOccurrenceEntity]. */
@Dao
interface RecurringOccurrenceDao {

    @Insert
    suspend fun insert(occurrence: RecurringOccurrenceEntity)

    @Update
    suspend fun update(occurrence: RecurringOccurrenceEntity)

    @Query("SELECT * FROM recurring_occurrences WHERE id = :id")
    suspend fun getById(id: String): RecurringOccurrenceEntity?

    @Query("SELECT * FROM recurring_occurrences WHERE template_id = :templateId ORDER BY scheduled_date DESC")
    fun getByTemplate(templateId: String): Flow<List<RecurringOccurrenceEntity>>

    @Query("SELECT * FROM recurring_occurrences ORDER BY scheduled_date DESC")
    fun getAll(): Flow<List<RecurringOccurrenceEntity>>

    @Query("SELECT * FROM recurring_occurrences WHERE template_id = :templateId AND scheduled_date = :scheduledDate LIMIT 1")
    suspend fun findByTemplateAndDate(templateId: String, scheduledDate: String): RecurringOccurrenceEntity?
}
