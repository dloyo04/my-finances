package com.myfinances.recurring.usecase

import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.repository.RecurringOccurrenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/**
 * In-memory fake of [RecurringOccurrenceRepository] for use-case unit tests.
 *
 * A hand-written fake, not a mocking framework, per project test conventions.
 */
class FakeRecurringOccurrenceRepository(
    initialOccurrences: List<RecurringOccurrence> = emptyList(),
) : RecurringOccurrenceRepository {

    private val occurrences = linkedMapOf<String, RecurringOccurrence>().apply {
        initialOccurrences.forEach { put(it.id, it) }
    }

    override suspend fun save(occurrence: RecurringOccurrence) {
        occurrences[occurrence.id] = occurrence
    }

    override suspend fun update(occurrence: RecurringOccurrence) {
        occurrences[occurrence.id] = occurrence
    }

    override suspend fun getById(id: String): RecurringOccurrence? = occurrences[id]

    override fun getByTemplate(templateId: String): Flow<List<RecurringOccurrence>> =
        flowOf(occurrences.values.filter { it.templateId == templateId })

    override fun getAll(): Flow<List<RecurringOccurrence>> = flowOf(occurrences.values.toList())

    override suspend fun findByTemplateAndDate(templateId: String, scheduledDate: LocalDate): RecurringOccurrence? =
        occurrences.values.firstOrNull { it.templateId == templateId && it.scheduledDate == scheduledDate }
}
