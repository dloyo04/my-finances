package com.nomoney.backup.data.mapper

import com.nomoney.backup.data.dto.RecurringOccurrenceDto
import com.nomoney.backup.data.dto.RecurringTemplateDto
import com.nomoney.backup.data.dto.toDomain
import com.nomoney.backup.data.dto.toDto
import com.nomoney.recurring.domain.RecurringFrequency
import com.nomoney.recurring.domain.RecurringOccurrence
import com.nomoney.recurring.domain.RecurringOccurrenceStatus
import com.nomoney.recurring.domain.RecurringTemplate
import com.nomoney.recurring.domain.RecurringTemplateStatus

fun RecurringTemplate.toDto(): RecurringTemplateDto = RecurringTemplateDto(
    id = id,
    name = name,
    description = description,
    amount = amount.toDto(),
    sourceId = sourceId,
    destinationId = destinationId,
    categoryId = categoryId,
    startDate = startDate,
    endDate = endDate,
    frequency = frequency.name,
    lastOccurrence = lastOccurrence,
    nextOccurrence = nextOccurrence,
    status = status.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun RecurringTemplateDto.toDomain(): RecurringTemplate = RecurringTemplate(
    id = id,
    name = name,
    description = description,
    amount = amount.toDomain(),
    sourceId = sourceId,
    destinationId = destinationId,
    categoryId = categoryId,
    startDate = startDate,
    endDate = endDate,
    frequency = RecurringFrequency.valueOf(frequency),
    lastOccurrence = lastOccurrence,
    nextOccurrence = nextOccurrence,
    status = RecurringTemplateStatus.valueOf(status),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun RecurringOccurrence.toDto(): RecurringOccurrenceDto = RecurringOccurrenceDto(
    id = id,
    templateId = templateId,
    scheduledDate = scheduledDate,
    status = status.name,
    generatedEntryId = generatedEntryId,
    notes = notes,
)

fun RecurringOccurrenceDto.toDomain(): RecurringOccurrence = RecurringOccurrence(
    id = id,
    templateId = templateId,
    scheduledDate = scheduledDate,
    status = RecurringOccurrenceStatus.valueOf(status),
    generatedEntryId = generatedEntryId,
    notes = notes,
)
