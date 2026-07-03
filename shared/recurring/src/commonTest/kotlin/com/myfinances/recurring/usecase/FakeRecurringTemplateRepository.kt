package com.myfinances.recurring.usecase

import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import com.myfinances.recurring.repository.RecurringTemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/**
 * In-memory fake of [RecurringTemplateRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeRecurringTemplateRepository(
    initialTemplates: List<RecurringTemplate> = emptyList(),
) : RecurringTemplateRepository {

    private val templates = linkedMapOf<String, RecurringTemplate>().apply {
        initialTemplates.forEach { put(it.id, it) }
    }

    override suspend fun create(template: RecurringTemplate) {
        templates[template.id] = template
    }

    override suspend fun update(template: RecurringTemplate) {
        templates[template.id] = template
    }

    override suspend fun getById(id: String): RecurringTemplate? = templates[id]

    override fun listActive(): Flow<List<RecurringTemplate>> =
        flowOf(templates.values.filter { it.status == RecurringTemplateStatus.ACTIVE })

    override fun getAll(): Flow<List<RecurringTemplate>> = flowOf(templates.values.toList())

    override suspend fun archive(id: String) {
        val existing = templates[id] ?: return
        templates[id] = existing.copy(status = RecurringTemplateStatus.CANCELLED)
    }

    override suspend fun findDueForProcessing(asOfDate: LocalDate): List<RecurringTemplate> =
        templates.values.filter { template ->
            template.status == RecurringTemplateStatus.ACTIVE &&
                (template.nextOccurrence == null || template.nextOccurrence <= asOfDate)
        }

    override suspend fun updateLastOccurrence(
        templateId: String,
        lastOccurrence: LocalDate,
        nextOccurrence: LocalDate?,
        status: RecurringTemplateStatus,
    ) {
        val existing = templates[templateId] ?: return
        templates[templateId] = existing.copy(
            lastOccurrence = lastOccurrence,
            nextOccurrence = nextOccurrence,
            status = status,
        )
    }
}
