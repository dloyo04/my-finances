package com.myfinances.recurring.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.recurring.domain.RecurringFrequency
import com.myfinances.recurring.domain.RecurringTemplate
import com.myfinances.recurring.domain.RecurringTemplateStatus
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/** Converts a persisted [RecurringTemplateEntity] back into the domain [RecurringTemplate] it represents. */
fun RecurringTemplateEntity.toDomain(): RecurringTemplate = RecurringTemplate(
    id = id,
    name = name,
    description = description,
    amount = Money(BigDecimal.parseString(amount), CurrencyCode(currency)),
    sourceId = sourceId,
    destinationId = destinationId,
    categoryId = categoryId,
    startDate = LocalDate.parse(startDate),
    endDate = endDate?.let { LocalDate.parse(it) },
    frequency = RecurringFrequency.valueOf(frequency),
    lastOccurrence = lastOccurrence?.let { LocalDate.parse(it) },
    nextOccurrence = nextOccurrence?.let { LocalDate.parse(it) },
    status = RecurringTemplateStatus.valueOf(status),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)

/** Converts a domain [RecurringTemplate] into its Room persistence adapter. */
fun RecurringTemplate.toEntity(): RecurringTemplateEntity = RecurringTemplateEntity(
    id = id,
    name = name,
    description = description,
    amount = amount.amount.toStringExpanded(),
    currency = amount.currency.value,
    sourceId = sourceId,
    destinationId = destinationId,
    categoryId = categoryId,
    startDate = startDate.toString(),
    endDate = endDate?.toString(),
    frequency = frequency.name,
    lastOccurrence = lastOccurrence?.toString(),
    nextOccurrence = nextOccurrence?.toString(),
    status = status.name,
    createdAt = createdAt.toEpochMilliseconds(),
    updatedAt = updatedAt.toEpochMilliseconds(),
)
