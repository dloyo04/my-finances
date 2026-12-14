package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money

/**
 * Pure aggregation feeding the Dashboard home screen: buckets [ProfitAndLossReport.expensesByCategory]
 * into a top-N-plus-"Otros" breakdown, ranks and bounds the recent-movements list, and derives
 * the income/expense split and the empty-state flag. No I/O — mirrors [DashboardService.summarize]
 * and [NetWorthService.compute]'s pattern; [com.myfinances.reporting.usecase.GetDashboardHomeUseCase]
 * is the only fetch-then-delegate wrapper around it.
 */
class DashboardHomeService {

    companion object {
        /**
         * [com.myfinances.designsystem.BiyuyoTheme.categoryPalette] has exactly 5 colors — a 6th
         * named category would have no hue to draw with, so this cap is a domain contract, not a
         * UI choice. `:feature:ledger` carries a guard test asserting the palette is at least
         * this long.
         */
        const val MAX_NAMED_CATEGORIES = 5

        /** Recent-movements list bound — never padded when fewer entries exist. */
        const val MAX_RECENT_ENTRIES = 5

        private const val OTROS_LABEL = "Otros"

        private val SHARE_MODE = DecimalMode(decimalPrecision = 20, roundingMode = RoundingMode.ROUND_HALF_TO_EVEN, scale = 4L)
        private val HUNDRED: BigDecimal = BigDecimal.fromInt(100)
    }

    /**
     * Builds the full [DashboardHome] from an already-computed [summary] and [profitAndLoss]
     * (both under [com.myfinances.ledger.domain.DebtFilter.ALL] — see
     * [com.myfinances.reporting.usecase.GetDashboardHomeUseCase]), plus the raw [entries] used
     * for the recent-movements list and the empty-state flag.
     */
    fun build(
        summary: DashboardSummary,
        profitAndLoss: ProfitAndLossReport,
        entries: List<LedgerEntry>,
        accountNamesById: Map<String, String> = emptyMap(),
        categoryNamesById: Map<String, String> = emptyMap(),
        categoryIconsById: Map<String, String?> = emptyMap(),
        categoryColorsById: Map<String, String?> = emptyMap(),
    ): DashboardHome {
        val liveEntries = entries.filter { it.archivedAt == null }

        return DashboardHome(
            summary = summary,
            recentEntries = buildRecentEntries(
                liveEntries = liveEntries,
                accountNamesById = accountNamesById,
                categoryNamesById = categoryNamesById,
                categoryIconsById = categoryIconsById,
                categoryColorsById = categoryColorsById,
            ),
            categoryShares = buildCategoryShares(profitAndLoss.expensesByCategory, summary.reportingCurrency),
            incomeShare = buildIncomeShare(summary.totalIncome, summary.totalExpenses),
            // "zero unarchived ledger entries, any period" — a nonzero opening balance never
            // counts, this is purely about whether the ledger itself has been touched.
            hasNoEntries = liveEntries.isEmpty(),
        )
    }

    private fun buildRecentEntries(
        liveEntries: List<LedgerEntry>,
        accountNamesById: Map<String, String>,
        categoryNamesById: Map<String, String>,
        categoryIconsById: Map<String, String?>,
        categoryColorsById: Map<String, String?>,
    ): List<RecentEntry> =
        liveEntries
            .sortedByDescending { it.occurredAt }
            .take(MAX_RECENT_ENTRIES)
            .map { entry ->
                // the debit leg: for a single-posting entry this is its only posting; for a
                // transfer's two postings, sign — not list/row order, which Room never
                // guarantees — is what actually identifies which leg is the debit
                val posting = entry.postings.minBy { it.amount }
                RecentEntry(
                    id = entry.id,
                    entryType = entry.entryType,
                    payee = entry.payee,
                    categoryId = entry.categoryId,
                    amount = Money(posting.amount, posting.currency),
                    occurredAt = entry.occurredAt,
                    accountName = accountNamesById[posting.accountId],
                    categoryName = entry.categoryId?.let { categoryNamesById[it] },
                    categoryIcon = entry.categoryId?.let { categoryIconsById[it] },
                    categoryColor = entry.categoryId?.let { categoryColorsById[it] },
                    note = entry.note,
                )
            }

    private fun buildIncomeShare(totalIncome: Money, totalExpenses: Money): BigDecimal? {
        val totalFlow = totalIncome.amount.add(totalExpenses.amount)
        if (totalFlow.compareTo(BigDecimal.ZERO) == 0) return null
        return totalIncome.amount.divide(totalFlow, SHARE_MODE)
    }

    private data class Bucket(val categoryId: String?, val categoryName: String, val amount: BigDecimal)

    private fun buildCategoryShares(
        expensesByCategory: List<CategoryBreakdownEntry>,
        reportingCurrency: CurrencyCode,
    ): List<CategoryShare> {
        val nonZero = expensesByCategory.filter { it.amount.amount.compareTo(BigDecimal.ZERO) != 0 }
        if (nonZero.isEmpty()) return emptyList()

        val sorted = nonZero.sortedByDescending { it.amount.amount }
        val total = sorted.fold(BigDecimal.ZERO) { acc, entry -> acc.add(entry.amount.amount) }

        val named = sorted.take(MAX_NAMED_CATEGORIES)
        val rest = sorted.drop(MAX_NAMED_CATEGORIES)

        val buckets = named.map { Bucket(it.categoryId, it.categoryName, it.amount.amount) } +
            if (rest.isEmpty()) {
                emptyList()
            } else {
                listOf(
                    Bucket(
                        categoryId = null,
                        categoryName = OTROS_LABEL,
                        amount = rest.fold(BigDecimal.ZERO) { acc, entry -> acc.add(entry.amount.amount) },
                    ),
                )
            }

        var runningPercent = BigDecimal.ZERO
        return buckets.mapIndexed { index, bucket ->
            // the last bucket absorbs whatever rounding remainder the earlier ones left behind,
            // so the shares always sum to exactly 100 and the donut never has a gap
            val percent = if (index == buckets.lastIndex) {
                HUNDRED.subtract(runningPercent, SHARE_MODE)
            } else {
                bucket.amount.multiply(HUNDRED, SHARE_MODE).divide(total, SHARE_MODE)
            }
            runningPercent = runningPercent.add(percent)
            CategoryShare(
                categoryId = bucket.categoryId,
                categoryName = bucket.categoryName,
                amount = Money(bucket.amount, reportingCurrency),
                sharePercent = percent,
            )
        }
    }
}
