package com.myfinances.recurring.repository

import com.myfinances.recurring.domain.RecurringOccurrence
import kotlinx.coroutines.flow.Flow

/**
 * Port (interface) for persisting and retrieving [RecurringOccurrence] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomRecurringOccurrenceRepository`) implements it in the data layer.
 */
interface RecurringOccurrenceRepository {

    /** Persists a new occurrence (typically already marked GENERATED or SKIPPED). */
    suspend fun save(occurrence: RecurringOccurrence)

    /** Persists changes to an existing occurrence. */
    suspend fun update(occurrence: RecurringOccurrence)

    /** Returns the occurrence identified by [id], or null if none exists. */
    suspend fun getById(id: String): RecurringOccurrence?

    /** Reactive stream of every occurrence generated for [templateId], most recent first. */
    fun getByTemplate(templateId: String): Flow<List<RecurringOccurrence>>
}
