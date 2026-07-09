package com.myfinances.recurring.repository

import com.myfinances.recurring.domain.RecurringOccurrence
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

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

    /**
     * Reactive stream of every occurrence across every template, including ones
     * [getByTemplate] and [findByTemplateAndDate] never surface on their own.
     *
     * Used by export/backup paths that need the full occurrence set regardless of template.
     */
    fun getAll(): Flow<List<RecurringOccurrence>>

    /**
     * The occurrence already recorded for [templateId] on [scheduledDate], if any.
     *
     * Used as an idempotency check before generating a new occurrence/ledger entry for
     * a given template+date: if one is already recorded, a prior run got far enough to
     * persist it, and re-processing that same date must not create a duplicate.
     */
    suspend fun findByTemplateAndDate(templateId: String, scheduledDate: LocalDate): RecurringOccurrence?
}
