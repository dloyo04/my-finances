package com.myfinances.exchange.db

import com.myfinances.exchange.domain.ExchangeRateSource
import kotlinx.datetime.LocalDate

/** Converts a persisted [ExchangeRateSourceEntity] back into the domain [ExchangeRateSource] it represents. */
fun ExchangeRateSourceEntity.toDomain(): ExchangeRateSource = ExchangeRateSource(
    id = id,
    name = name,
    note = note,
    archivedAt = archivedAt?.let { LocalDate.parse(it) },
)

/** Converts a domain [ExchangeRateSource] into its Room persistence adapter. */
fun ExchangeRateSource.toEntity(): ExchangeRateSourceEntity = ExchangeRateSourceEntity(
    id = id,
    name = name,
    note = note,
    archivedAt = archivedAt?.toString(),
)
