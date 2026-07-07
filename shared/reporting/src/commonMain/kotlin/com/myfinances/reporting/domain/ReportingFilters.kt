package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Shared filter predicate for reporting services: selects non-archived economic
 * entries whose single posting matches [reportingCurrency] and whose occurred-at
 * date falls within [from]..[to] (inclusive).
 */
fun LedgerEntry.isEconomicInPeriod(
    from: LocalDate,
    to: LocalDate,
    reportingCurrency: CurrencyCode,
): Boolean =
    archivedAt == null &&
        isEconomicEvent &&
        occurredAt.toLocalDateTime(TimeZone.UTC).date.let { it >= from && it <= to } &&
        postings.single().currency == reportingCurrency
