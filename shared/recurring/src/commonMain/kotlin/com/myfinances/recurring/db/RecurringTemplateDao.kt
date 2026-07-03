package com.myfinances.recurring.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Room data access object for [RecurringTemplateEntity].
 *
 * [findDueForProcessing] is a one-shot suspend query (not a [Flow]) because it feeds a
 * batch-processing use case, not a UI screen; a template is due when it is ACTIVE and
 * either has never run ([RecurringTemplateEntity.nextOccurrence] is null) or its next
 * occurrence is on or before [asOfDate].
 */
@Dao
interface RecurringTemplateDao {

    @Insert
    suspend fun insert(template: RecurringTemplateEntity)

    @Update
    suspend fun update(template: RecurringTemplateEntity)

    @Query("SELECT * FROM recurring_templates WHERE id = :id")
    suspend fun getById(id: String): RecurringTemplateEntity?

    @Query("SELECT * FROM recurring_templates")
    fun getAll(): Flow<List<RecurringTemplateEntity>>

    @Query("SELECT * FROM recurring_templates WHERE status = 'ACTIVE'")
    fun listActive(): Flow<List<RecurringTemplateEntity>>

    @Query(
        "SELECT * FROM recurring_templates WHERE status = 'ACTIVE' " +
            "AND (next_occurrence IS NULL OR next_occurrence <= :asOfDate)",
    )
    suspend fun findDueForProcessing(asOfDate: String): List<RecurringTemplateEntity>

    @Query(
        "UPDATE recurring_templates SET last_occurrence = :lastOccurrence, " +
            "next_occurrence = :nextOccurrence, status = :status WHERE id = :templateId",
    )
    suspend fun updateLastOccurrence(
        templateId: String,
        lastOccurrence: String,
        nextOccurrence: String?,
        status: String,
    )
}
