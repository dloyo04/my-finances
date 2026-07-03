package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.categorization.repository.CategoryRepository
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.exchange.domain.NoRateAvailableException
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/**
 * Profit & loss reporting with hierarchical category drill-down.
 *
 * Reads `:shared:ledger` entries and `:shared:categorization` categories; never writes to
 * either. Category rollup follows `Category.parentId`'s self-reference: a parent category's
 * total includes every descendant's amount.
 */
class ProfitAndLossService(
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val categoryRepository: CategoryRepository,
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
    private val exchangeRateService: ExchangeRateService = ExchangeRateService(),
) {

    private companion object {
        val PERCENT_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED: BigDecimal = BigDecimal.fromInt(100)
    }

    /** Builds the P&L for [from]..[to], in [reportingCurrency], converting via [sourceId]. */
    suspend fun getProfitAndLoss(
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
        sourceId: String,
    ): ProfitAndLossReport {
        val entries = ledgerEntryRepository.getAll().first()
        val categories = categoryRepository.getAll().first()
        val quotes = exchangeRateQuoteRepository.getAllQuotes().first()
        return summarize(entries, categories, from, to, reportingCurrency, quotes, sourceId)
    }

    /**
     * Pure aggregation — no I/O, unit-testable directly.
     *
     * Entries denominated in another currency are converted into [reportingCurrency] via
     * [ExchangeRateService.convert] using [sourceId]; an entry whose rate is unavailable is
     * excluded from every total (including its category breakdown) and its id recorded in
     * [ProfitAndLossReport.skippedEntryIds] instead of silently zeroed or crashing the report.
     */
    fun summarize(
        entries: List<LedgerEntry>,
        categories: List<Category>,
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
        quotes: List<ExchangeRateQuote> = emptyList(),
        sourceId: String = "",
    ): ProfitAndLossReport {
        val periodEntries = entries.filter { entry ->
            entry.archivedAt == null &&
                entry.isEconomicEvent &&
                entry.occurredAt.toLocalDateTime(TimeZone.UTC).date.let { it >= from && it <= to }
        }

        val skippedEntryIds = mutableListOf<String>()

        fun convertedAmountOf(entry: LedgerEntry): Money? {
            val posting = entry.postings.single()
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
                skippedEntryIds += entry.id
                null
            }
        }

        val convertedEntries = periodEntries.mapNotNull { entry ->
            convertedAmountOf(entry)?.let { entry to it }
        }

        val incomeEntries = convertedEntries.filter { (entry, _) -> entry.entryType == EntryType.INCOME }
        val expenseEntries = convertedEntries.filter { (entry, _) -> entry.entryType == EntryType.EXPENSE }

        val totalIncome = incomeEntries
            .fold(Money.zero(reportingCurrency)) { acc, (_, money) -> acc + money }
        val totalExpenses = expenseEntries
            .fold(Money.zero(reportingCurrency)) { acc, (_, money) -> acc + Money(money.amount.abs(), reportingCurrency) }

        val incomeByCategory = buildCategoryBreakdown(
            incomeEntries,
            categories.filter { it.kind == CategoryKind.INCOME || it.kind == CategoryKind.BOTH },
            reportingCurrency,
            useAbsoluteValue = false,
        )
        val expensesByCategory = buildCategoryBreakdown(
            expenseEntries,
            categories.filter { it.kind == CategoryKind.EXPENSE || it.kind == CategoryKind.BOTH },
            reportingCurrency,
            useAbsoluteValue = true,
        )

        return ProfitAndLossReport(
            from = from,
            to = to,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            net = totalIncome - totalExpenses,
            incomeByCategory = incomeByCategory,
            expensesByCategory = expensesByCategory,
            skippedEntryIds = skippedEntryIds.distinct(),
        )
    }

    /**
     * Compares [current] against the prior period of equal length ending the day before
     * [current]'s start (month-over-month usage: pass two consecutive-month P&Ls; year-over-year
     * usage: pass the same period one year apart). Both reports MUST share a currency.
     */
    fun compare(current: ProfitAndLossReport, previous: ProfitAndLossReport): PeriodComparison {
        val netChange = current.net - previous.net
        val netChangePercent = if (previous.net.amount.compareTo(BigDecimal.ZERO) == 0) {
            null
        } else {
            netChange.amount.multiply(HUNDRED, PERCENT_MODE).divide(previous.net.amount, PERCENT_MODE)
        }
        return PeriodComparison(current, previous, netChange, netChangePercent)
    }

    /**
     * Convenience for month-over-month: given [asOfMonth] (any date in the target month),
     * returns the calendar-month range immediately preceding it.
     */
    fun previousMonthRange(asOfMonth: LocalDate): Pair<LocalDate, LocalDate> {
        val firstOfThisMonth = LocalDate(asOfMonth.year, asOfMonth.monthNumber, 1)
        val lastOfPreviousMonth = firstOfThisMonth.minus(DatePeriod(days = 1))
        val firstOfPreviousMonth = LocalDate(lastOfPreviousMonth.year, lastOfPreviousMonth.monthNumber, 1)
        return firstOfPreviousMonth to lastOfPreviousMonth
    }

    /**
     * Convenience for year-over-year: given [from]..[to], returns the same range shifted back
     * exactly one year (Feb 29 clamps to Feb 28 in a non-leap target year).
     */
    fun previousYearRange(from: LocalDate, to: LocalDate): Pair<LocalDate, LocalDate> =
        shiftYear(from, -1) to shiftYear(to, -1)

    private fun shiftYear(date: LocalDate, years: Int): LocalDate {
        val targetYear = date.year + years
        val lastDayOfTargetMonth = run {
            val firstOfNextMonth = if (date.monthNumber == 12) {
                LocalDate(targetYear + 1, 1, 1)
            } else {
                LocalDate(targetYear, date.monthNumber + 1, 1)
            }
            firstOfNextMonth.minus(DatePeriod(days = 1)).dayOfMonth
        }
        val day = minOf(date.dayOfMonth, lastDayOfTargetMonth)
        return LocalDate(targetYear, date.monthNumber, day)
    }

    private fun buildCategoryBreakdown(
        entries: List<Pair<LedgerEntry, Money>>,
        categories: List<Category>,
        reportingCurrency: CurrencyCode,
        useAbsoluteValue: Boolean,
    ): List<CategoryBreakdownEntry> {
        val directAmounts = entries
            .mapNotNull { (entry, money) -> entry.categoryId?.let { it to money.amount } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, amounts) ->
                val sum = amounts.fold(BigDecimal.ZERO) { acc, amount -> acc.add(amount) }
                Money(if (useAbsoluteValue) sum.abs() else sum, reportingCurrency)
            }

        val childrenByParent = categories.groupBy { it.parentId }

        fun buildNode(category: Category): CategoryBreakdownEntry {
            val childNodes = childrenByParent[category.id].orEmpty().map { buildNode(it) }
            val ownAmount = directAmounts[category.id] ?: Money.zero(reportingCurrency)
            val total = childNodes.fold(ownAmount) { acc, child -> acc + child.amount }
            return CategoryBreakdownEntry(
                categoryId = category.id,
                categoryName = category.name,
                amount = total,
                children = childNodes,
            )
        }

        return childrenByParent[null].orEmpty().map { buildNode(it) }
    }
}
