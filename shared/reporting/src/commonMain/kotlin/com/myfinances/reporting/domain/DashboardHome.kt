package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.AlertLevel
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.Money
import kotlin.time.Instant

data class LowBalanceAlert(
    val accountId: String,
    val accountName: String,
    val currentBalance: Money,
    val minimumBalance: Money,
    val level: AlertLevel,
)

/**
 * Everything the Dashboard home screen needs from one query: hero totals and per-account
 * balances ([summary]), a bounded recent-movements list ([recentEntries]), a top-N category
 * breakdown ([categoryShares]), the income/expense split of this period's flow ([incomeShare]),
 * and whether the ledger has any entries at all ([hasNoEntries]).
 *
 * [summary] and [categoryShares] are both derived under [com.myfinances.ledger.domain.DebtFilter.ALL]
 * — see [GetDashboardHomeUseCase] — so a debt-tagged entry is never counted in the hero total
 * while silently missing from the donut, or vice-versa.
 */
data class DashboardHome(
    val summary: DashboardSummary,
    val recentEntries: List<RecentEntry>,
    val categoryShares: List<CategoryShare>,
    val incomeShare: BigDecimal?,
    val hasNoEntries: Boolean,
    val lowBalanceAlerts: List<LowBalanceAlert> = emptyList(),
)

/**
 * One slice of the category donut. At most [DashboardHomeService.MAX_NAMED_CATEGORIES] carry a
 * real [categoryId]; any remainder collapses into one synthetic "Otros" bucket with
 * [categoryId] `null`. [sharePercent] is on a 0..100 scale, and every [DashboardHome.categoryShares]
 * list's shares sum to exactly 100 — the last bucket absorbs the rounding remainder so the donut
 * never has a gap.
 */
data class CategoryShare(
    val categoryId: String?,
    val categoryName: String,
    val amount: Money,
    val sharePercent: BigDecimal,
)

/**
 * One row of the bounded recent-movements list, newest first. [amount] is the entry's first
 * posting, signed in that posting's own currency — for a TRANSFER this is the debit leg.
 */
data class RecentEntry(
    val id: String,
    val entryType: EntryType,
    val payee: String?,
    val categoryId: String?,
    val amount: Money,
    val occurredAt: Instant,
    val accountName: String? = null,
    val categoryName: String? = null,
    val categoryIcon: String? = null,
    val categoryColor: String? = null,
    val note: String? = null,
)
