package com.myfinances.recurring.repository

import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Port (interface) for persisting and retrieving [RecurringTemplate] records.
 *
 * This boundary lives in the domain layer; the Room-backed adapter
 * (`RoomRecurringTemplateRepository`) implements it in the data layer.
 *
 * Named `create`/`update` (rather than the spec brief's single "save") to match this
 * project's established repository convention (see `IncomeSourceRepository`,
 * `CategoryRepository`, `ExchangeRateSourceRepository`).
 */
interface RecurringTemplateRepository {

    /** Persists a new recurring template. */
    suspend fun create(template: RecurringTemplate)

    /** Persists changes to an existing recurring template. */
    suspend fun update(template: RecurringTemplate)

    /** Returns the template identified by [id], or null if none exists. */
    suspend fun getById(id: String): RecurringTemplate?

    /** Reactive stream of every template with [RecurringTemplateStatus.ACTIVE]. */
    fun listActive(): Flow<List<RecurringTemplate>>

    /** Reactive stream of every template, regardless of status. */
    fun getAll(): Flow<List<RecurringTemplate>>

    /** Marks the template identified by [id] as [RecurringTemplateStatus.CANCELLED]. */
    suspend fun archive(id: String)

    /**
     * One-shot snapshot of every template due for processing on or before [asOfDate]:
     * [RecurringTemplateStatus.ACTIVE] AND ([RecurringTemplate.nextOccurrence] is null OR `<= asOfDate`).
     */
    suspend fun findDueForProcessing(asOfDate: LocalDate): List<RecurringTemplate>

    /** Atomically updates [templateId]'s last/next occurrence dates and status. */
    suspend fun updateLastOccurrence(
        templateId: String,
        lastOccurrence: LocalDate,
        nextOccurrence: LocalDate?,
        status: RecurringTemplateStatus,
    )
}
