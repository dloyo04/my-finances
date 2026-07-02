package com.myfinances.sources.db

import com.myfinances.sources.domain.IncomeSource
import kotlinx.datetime.Instant

/** Converts a persisted [IncomeSourceEntity] back into the domain [IncomeSource] it represents. */
fun IncomeSourceEntity.toDomain(): IncomeSource = IncomeSource(
    id = id,
    name = name,
    isSeparateContext = isSeparateContext,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt?.let { Instant.fromEpochMilliseconds(it) },
)

/** Converts a domain [IncomeSource] into its Room persistence adapter. */
fun IncomeSource.toEntity(): IncomeSourceEntity = IncomeSourceEntity(
    id = id,
    name = name,
    isSeparateContext = isSeparateContext,
    sortOrder = sortOrder,
    icon = icon,
    color = color,
    archivedAt = archivedAt?.toEpochMilliseconds(),
)
