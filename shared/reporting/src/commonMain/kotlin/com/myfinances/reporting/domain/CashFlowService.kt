package com.myfinances.reporting.domain

import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.exchange.domain.NoRateAvailableException
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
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
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
    private val exchangeRateService: ExchangeRateService = ExchangeRateService(),
) {

    /**
     * Fetches every non-archived entry and buckets postings on liquid accounts (see [bucket]
     * for the pure aggregation). [accountFilter], when non-null, restricts to postings on those
     * account ids only (defaults to all accounts). [sourceId] selects which exchange-rate
     * source to use when converting postings denominated in another currency.
     */
    suspend fun getCashFlow(
        from: LocalDate,
        to: LocalDate,
        interval: CashFlowInterval = CashFlowInterval.DAILY,
        reportingCurrency: CurrencyCode,
        sourceId: String,
        accountFilter: Set<String>? = null,
    ): CashFlowReport {
        val entries = ledgerEntryRepository.getAll().first()
        val quotes = exchangeRateQuoteRepository.getAllQuotes().first()
        return bucket(entries, from, to, interval, reportingCurrency, quotes, sourceId, accountFilter)
    }

    /**
     * Pure aggregation over already-fetched [entries] and [quotes] — no I/O, unit-testable
     * directly.
     *
     * Buckets every posting whose parent entry occurred within [from]..[to] (inclusive) into
     * [interval]-sized windows anchored at [from], summing inflows (positive postings) and
     * outflows (negative postings) per bucket. Postings in another currency are converted into
     * [reportingCurrency] via [ExchangeRateService.convert] using [sourceId]; a posting whose
     * rate is unavailable is excluded and its id recorded in [CashFlowReport.skippedPostingIds]
     * rather than silently dropped or crashing the whole report.
     *
     * The running balance's true starting point is DERIVED, not caller-supplied: every
     * non-archived posting dated strictly before [from] (matching [accountFilter] if given) is
     * summed into the opening balance, using the same conversion rules. This makes "running
     * balance" mean the actual account balance carried into the period, not just the net change
     * since [from].
     */
    fun bucket(
        entries: List<LedgerEntry>,
        from: LocalDate,
        to: LocalDate,
        interval: CashFlowInterval,
        reportingCurrency: CurrencyCode,
        quotes: List<ExchangeRateQuote> = emptyList(),
        sourceId: String = "",
        accountFilter: Set<String>? = null,
    ): CashFlowReport {
        val bucketDates = generateBucketStarts(from, to, interval)
        if (bucketDates.isEmpty()) return CashFlowReport(emptyList())

        val skippedPostingIds = mutableListOf<String>()

        fun convertPosting(entry: LedgerEntry, posting: com.myfinances.ledger.domain.Posting): Money? {
            val money = Money(posting.amount, posting.currency)
            if (money.currency == reportingCurrency) return money
            return try {
                exchangeRateService.convert(
                    quotes,
                    money,
                    reportingCurrency,
                    sourceId,
                    entry.occurredAt.toLocalDateTime(TimeZone.UTC).date,
                )
            } catch (e: NoRateAvailableException) {
                skippedPostingIds += posting.id
                null
            }
        }

        val relevantPostings = entries
            .filter { it.archivedAt == null }
            .flatMap { entry ->
                entry.postings
                    .filter { posting -> accountFilter == null || posting.accountId in accountFilter }
                    .mapNotNull { posting ->
                        val converted = convertPosting(entry, posting) ?: return@mapNotNull null
                        Triple(entry.occurredAt.toLocalDateTime(TimeZone.UTC).date, posting, converted)
                    }
            }

        val openingBalance = relevantPostings
            .filter { (date, _, _) -> date < from }
            .fold(Money.zero(reportingCurrency)) { acc, (_, _, converted) -> acc + converted }

        val postingsInRange = relevantPostings.filter { (date, _, _) -> date >= from && date <= to }

        var runningBalance = openingBalance
        return CashFlowReport(
            entries = bucketDates.mapIndexed { index, bucketStart ->
                val bucketEnd = if (index + 1 < bucketDates.size) {
                    bucketDates[index + 1].minus(DatePeriod(days = 1))
                } else {
                    to
                }

                val postingsInBucket = postingsInRange.filter { (date, _, _) -> date >= bucketStart && date <= bucketEnd }

                val inflows = postingsInBucket
                    .filter { (_, _, converted) -> converted.amount.compareTo(com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO) > 0 }
                    .fold(Money.zero(reportingCurrency)) { acc, (_, _, converted) -> acc + converted }

                val outflows = postingsInBucket
                    .filter { (_, _, converted) -> converted.amount.compareTo(com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO) < 0 }
                    .fold(Money.zero(reportingCurrency)) { acc, (_, _, converted) -> acc + Money(converted.amount.abs(), reportingCurrency) }

                val netChange = inflows - outflows
                runningBalance += netChange

                CashFlowEntry(
                    date = bucketStart,
                    inflows = inflows,
                    outflows = outflows,
                    netChange = netChange,
                    runningBalance = runningBalance,
                )
            },
            skippedPostingIds = skippedPostingIds.distinct(),
        )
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
