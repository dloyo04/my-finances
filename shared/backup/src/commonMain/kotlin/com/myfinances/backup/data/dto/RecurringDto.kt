package com.myfinances.backup.data.dto

import com.myfinances.backup.data.serialization.InstantIsoSerializer
import com.myfinances.backup.data.serialization.LocalDateIsoSerializer
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class RecurringTemplateDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val amount: MoneyDto,
    val sourceId: String? = null,
    val destinationId: String? = null,
    val categoryId: String? = null,
    @Serializable(with = LocalDateIsoSerializer::class)
    val startDate: LocalDate,
    @Serializable(with = LocalDateIsoSerializer::class)
    val endDate: LocalDate? = null,
    val frequency: String,
    @Serializable(with = LocalDateIsoSerializer::class)
    val lastOccurrence: LocalDate? = null,
    @Serializable(with = LocalDateIsoSerializer::class)
    val nextOccurrence: LocalDate? = null,
    val status: String,
    @Serializable(with = InstantIsoSerializer::class)
    val createdAt: Instant,
    @Serializable(with = InstantIsoSerializer::class)
    val updatedAt: Instant,
)

@Serializable
data class RecurringOccurrenceDto(
    val id: String,
    val templateId: String,
    @Serializable(with = LocalDateIsoSerializer::class)
    val scheduledDate: LocalDate,
    val status: String,
    val generatedEntryId: String? = null,
    val notes: String? = null,
)

@Serializable
data class RecurringPayload(
    val templates: List<RecurringTemplateDto>,
    val occurrences: List<RecurringOccurrenceDto>,
)
