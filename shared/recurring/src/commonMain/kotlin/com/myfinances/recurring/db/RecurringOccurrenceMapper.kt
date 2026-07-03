package com.myfinances.recurring.db

import com.myfinances.recurring.domain.RecurringOccurrence
import com.myfinances.recurring.domain.RecurringOccurrenceStatus
import kotlinx.datetime.LocalDate

/** Converts a persisted [RecurringOccurrenceEntity] back into the domain [RecurringOccurrence] it represents. */
fun RecurringOccurrenceEntity.toDomain(): RecurringOccurrence = RecurringOccurrence(
    id = id,
    templateId = templateId,
    scheduledDate = LocalDate.parse(scheduledDate),
    status = RecurringOccurrenceStatus.valueOf(status),
    generatedEntryId = generatedEntryId,
    notes = notes,
)

/** Converts a domain [RecurringOccurrence] into its Room persistence adapter. */
fun RecurringOccurrence.toEntity(): RecurringOccurrenceEntity = RecurringOccurrenceEntity(
    id = id,
    templateId = templateId,
    scheduledDate = scheduledDate.toString(),
    status = status.name,
    generatedEntryId = generatedEntryId,
    notes = notes,
)
