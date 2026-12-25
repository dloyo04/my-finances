package com.nomoney.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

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
) {

    private companion object {
        val PERCENT_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        val HUNDRED: BigDecimal = BigDecimal.fromInt(100)
    }

    /** Builds the P&L for [from]..[to], in [reportingCurrency]. */
    suspend fun getProfitAndLoss(
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
        linkedEntryIds: Set<String> = emptySet(),
    ): ProfitAndLossReport {
        val entries = ledgerEntryRepository.getAll().first()
        val categories = categoryRepository.getAll().first()
        return summarize(entries, categories, from, to, reportingCurrency, linkedEntryIds = linkedEntryIds)
    }

    /**
     * Pure aggregation — no I/O, unit-testable directly.
     *
     * Entries are further narrowed by [debtFilter] before income/expense totals and
     * category breakdowns are computed — under the default [DebtFilter.EXCLUDE_DEBT],
     * entries with a non-null `debtInfo` are excluded; an entry with `debtInfo == null`
     * is always treated as included except under [DebtFilter.ONLY_DEBT] (backward
     * compatible with historical, non-debt entries).
     */
    fun summarize(
        entries: List<LedgerEntry>,
        categories: List<Category>,
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
        debtFilter: DebtFilter = DebtFilter.EXCLUDE_DEBT,
        linkedEntryIds: Set<String> = emptySet(),
    ): ProfitAndLossReport {
        val periodEntries = entries.filter { it.id !in linkedEntryIds && it.isEconomicInPeriod(from, to, reportingCurrency, debtFilter) }

        val incomeEntries = periodEntries.filter { it.entryType == EntryType.INCOME }
        val expenseEntries = periodEntries.filter { it.entryType == EntryType.EXPENSE }

        val totalIncome = incomeEntries
            .fold(Money.zero(reportingCurrency)) { acc, entry -> acc + Money(entry.postings.single().amount, reportingCurrency) }
        val totalExpenses = expenseEntries
            .fold(Money.zero(reportingCurrency)) { acc, entry -> acc + Money(entry.postings.single().amount.abs(), reportingCurrency) }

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
        entries: List<LedgerEntry>,
        categories: List<Category>,
        reportingCurrency: CurrencyCode,
        useAbsoluteValue: Boolean,
    ): List<CategoryBreakdownEntry> {
        val directAmounts = entries
            .flatMap { entry ->
                if (entry.categoryAllocations.isNotEmpty()) {
                    // a split entry attributes its one posting across several categories, so
                    // each allocation contributes its own pair instead of one combined pair
                    entry.categoryAllocations.map { it.categoryId to it.amount.amount }
                } else {
                    entry.categoryId?.let { listOf(it to entry.postings.single().amount) } ?: emptyList()
                }
            }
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
