package com.myfinances.recurring.db

import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.repository.RecurringOccurrenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** Room-backed adapter for [RecurringOccurrenceRepository], delegating to [RecurringOccurrenceDao]. */
class RoomRecurringOccurrenceRepository(
    private val recurringOccurrenceDao: RecurringOccurrenceDao,
) : RecurringOccurrenceRepository {

    override suspend fun save(occurrence: RecurringOccurrence) {
        recurringOccurrenceDao.insert(occurrence.toEntity())
    }

    override suspend fun update(occurrence: RecurringOccurrence) {
        recurringOccurrenceDao.update(occurrence.toEntity())
    }

    override suspend fun getById(id: String): RecurringOccurrence? =
        recurringOccurrenceDao.getById(id)?.toDomain()

    override fun getByTemplate(templateId: String): Flow<List<RecurringOccurrence>> =
        recurringOccurrenceDao.getByTemplate(templateId).map { entities -> entities.map { it.toDomain() } }

    override fun getAll(): Flow<List<RecurringOccurrence>> =
        recurringOccurrenceDao.getAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun findByTemplateAndDate(templateId: String, scheduledDate: LocalDate): RecurringOccurrence? =
        recurringOccurrenceDao.findByTemplateAndDate(templateId, scheduledDate.toString())?.toDomain()
}
