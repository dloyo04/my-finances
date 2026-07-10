package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.matchesDebtFilter
import com.myfinances.money.CurrencyCode
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Shared filter predicate for reporting services: selects non-archived economic
 * entries whose single posting matches [reportingCurrency] and whose occurred-at
 * date falls within [from]..[to] (inclusive), further narrowed by [debtFilter].
 *
 * Every call site must pass [debtFilter] explicitly (or accept its
 * debt-excluding default) so behavior around debt-tagged entries stays a
 * deliberate choice rather than an accidental side effect of this shared
 * predicate changing.
 */
fun LedgerEntry.isEconomicInPeriod(
    from: LocalDate,
    to: LocalDate,
    reportingCurrency: CurrencyCode,
    debtFilter: DebtFilter = DebtFilter.EXCLUDE_DEBT,
): Boolean =
    archivedAt == null &&
        isEconomicEvent &&
        occurredAt.toLocalDateTime(TimeZone.UTC).date.let { it >= from && it <= to } &&
        postings.single().currency == reportingCurrency &&
        matchesDebtFilter(debtFilter)
