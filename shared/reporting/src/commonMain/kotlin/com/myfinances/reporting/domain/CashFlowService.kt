package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Bucketed cash-flow reporting. Reads `:shared:ledger` entries only; never writes.
 */
class CashFlowService(
    private val ledgerEntryRepository: LedgerEntryRepository,
) {

    /**
     * Fetches every non-archived entry and buckets postings on liquid... (see [bucket] for the
     * pure aggregation). [accountFilter], when non-null, restricts to postings on those account
     * ids only (defaults to all accounts).
     */
    suspend fun getCashFlow(
        from: LocalDate,
        to: LocalDate,
        interval: CashFlowInterval = CashFlowInterval.DAILY,
        reportingCurrency: CurrencyCode,
        accountFilter: Set<String>? = null,
        openingBalance: Money = Money.zero(reportingCurrency),
    ): List<CashFlowEntry> {
        val entries = ledgerEntryRepository.getAll().first()
        return bucket(entries, from, to, interval, reportingCurrency, accountFilter, openingBalance)
    }

    /**
     * Pure aggregation over already-fetched [entries] — no I/O, unit-testable directly.
     *
     * Buckets every posting whose parent entry occurred within [from]..[to] (inclusive) into
     * [interval]-sized windows anchored at [from], summing inflows (positive postings) and
     * outflows (negative postings) per bucket, and carries [openingBalance] forward as a
     * running total.
     */
    fun bucket(
        entries: List<LedgerEntry>,
        from: LocalDate,
        to: LocalDate,
        interval: CashFlowInterval,
        reportingCurrency: CurrencyCode,
        accountFilter: Set<String>? = null,
        openingBalance: Money = Money.zero(reportingCurrency),
    ): List<CashFlowEntry> {
        val bucketDates = generateBucketStarts(from, to, interval)
        if (bucketDates.isEmpty()) return emptyList()

        val relevantPostings = entries
            .filter { it.archivedAt == null }
            .flatMap { entry ->
                entry.postings
                    .filter { posting ->
                        posting.currency == reportingCurrency &&
                            (accountFilter == null || posting.accountId in accountFilter)
                    }
                    .map { entry.occurredAt.toLocalDateTime(TimeZone.UTC).date to it }
            }
            .filter { (date, _) -> date >= from && date <= to }

        var runningBalance = openingBalance
        return bucketDates.mapIndexed { index, bucketStart ->
            val bucketEnd = if (index + 1 < bucketDates.size) {
                bucketDates[index + 1].minus(DatePeriod(days = 1))
            } else {
                to
            }

            val postingsInBucket = relevantPostings.filter { (date, _) -> date >= bucketStart && date <= bucketEnd }

            val inflows = postingsInBucket
                .map { it.second }
                .filter { it.amount.compareTo(com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO) > 0 }
                .fold(Money.zero(reportingCurrency)) { acc, posting -> acc + Money(posting.amount, reportingCurrency) }

            val outflows = postingsInBucket
                .map { it.second }
                .filter { it.amount.compareTo(com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO) < 0 }
                .fold(Money.zero(reportingCurrency)) { acc, posting -> acc + Money(posting.amount.abs(), reportingCurrency) }

            val netChange = inflows - outflows
            runningBalance += netChange

            CashFlowEntry(
                date = bucketStart,
                inflows = inflows,
                outflows = outflows,
                netChange = netChange,
                runningBalance = runningBalance,
            )
        }
    }

    /** Generates bucket-start dates from [from] to [to] (inclusive), stepped by [interval]. */
    private fun generateBucketStarts(from: LocalDate, to: LocalDate, interval: CashFlowInterval): List<LocalDate> {
        if (from > to) return emptyList()
        val dates = mutableListOf<LocalDate>()
        var current = from
        while (current <= to) {
            dates.add(current)
            current = when (interval) {
                CashFlowInterval.DAILY -> current.plus(DatePeriod(days = 1))
                CashFlowInterval.WEEKLY -> current.plus(DatePeriod(days = 7))
                CashFlowInterval.MONTHLY -> addMonthsSafe(current, 1)
            }
        }
        return dates
    }

    private fun addMonthsSafe(date: LocalDate, months: Int): LocalDate {
        val totalMonths = (date.monthNumber - 1) + months
        val year = date.year + totalMonths.floorDiv(12)
        val month = totalMonths.mod(12) + 1
        val day = minOf(date.dayOfMonth, lastDayOfMonth(year, month))
        return LocalDate(year, month, day)
    }

    private fun lastDayOfMonth(year: Int, month: Int): Int {
        val firstOfNextMonth = if (month == 12) LocalDate(year + 1, 1, 1) else LocalDate(year, month + 1, 1)
        return firstOfNextMonth.minus(DatePeriod(days = 1)).dayOfMonth
    }
}
