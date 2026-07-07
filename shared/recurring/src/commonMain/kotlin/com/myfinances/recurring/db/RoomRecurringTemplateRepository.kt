package com.myfinances.recurring.db

import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

/**
 * Room-backed adapter for [RecurringTemplateRepository], delegating to [RecurringTemplateDao].
 *
 * [archive] marks the template CANCELLED (recurring templates have no independent
 * `archivedAt` column — [RecurringTemplateStatus.CANCELLED] already means "no longer
 * processed", so a second soft-delete flag would be redundant).
 */
class RoomRecurringTemplateRepository(
    private val recurringTemplateDao: RecurringTemplateDao,
) : RecurringTemplateRepository {

    override suspend fun create(template: RecurringTemplate) {
        recurringTemplateDao.insert(template.toEntity())
    }

    override suspend fun update(template: RecurringTemplate) {
        recurringTemplateDao.update(template.toEntity())
    }

    override suspend fun getById(id: String): RecurringTemplate? =
        recurringTemplateDao.getById(id)?.toDomain()

    override fun listActive(): Flow<List<RecurringTemplate>> =
        recurringTemplateDao.listActive().map { entities -> entities.map { it.toDomain() } }

    override fun getAll(): Flow<List<RecurringTemplate>> =
        recurringTemplateDao.getAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun archive(id: String) {
        val existing = recurringTemplateDao.getById(id) ?: return
        recurringTemplateDao.update(
            existing.copy(
                status = RecurringTemplateStatus.CANCELLED.name,
                updatedAt = Clock.System.now().toEpochMilliseconds(),
            )
        )
    }

    override suspend fun findDueForProcessing(asOfDate: LocalDate): List<RecurringTemplate> =
        recurringTemplateDao.findDueForProcessing(asOfDate.toString()).map { it.toDomain() }

    override suspend fun updateLastOccurrence(
        templateId: String,
        lastOccurrence: LocalDate,
        nextOccurrence: LocalDate?,
        status: RecurringTemplateStatus,
    ) {
        recurringTemplateDao.updateLastOccurrence(
            templateId = templateId,
            lastOccurrence = lastOccurrence.toString(),
            nextOccurrence = nextOccurrence?.toString(),
            status = status.name,
        )
    }
}
