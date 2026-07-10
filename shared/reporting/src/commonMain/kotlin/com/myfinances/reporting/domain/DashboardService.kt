package com.myfinances.reporting.domain

import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.PostingWithArchiveFlag
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Reporting is purely derived / read-only: it never writes to `:shared:ledger`'s
 * repositories and owns no database of its own. [accountRepository] and [ledgerEntryRepository]
 * are read-only ports supplied via constructor; [summarize] is the pure, I/O-free aggregation
 * step, unit-testable directly without a database (mirrors `ExchangeRateService`'s pattern).
 */
class DashboardService(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val balanceService: BalanceService = BalanceService(),
) {

    /**
     * Builds the full dashboard snapshot for [from]..[to], in [reportingCurrency].
     *
     * Income/expense/cashflow totals only include entries whose single economic posting is
     * denominated in [reportingCurrency] — no cross-currency conversion happens here.
     */
    suspend fun getDashboardSummary(
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
    ): DashboardSummary {
        val accounts = accountRepository.getAll().first()
        val entries = ledgerEntryRepository.getAll().first()
        return summarize(accounts, entries, from, to, reportingCurrency)
    }

    /**
     * Pure aggregation: given already-fetched [accounts] and [entries], derives the dashboard
     * snapshot for [from]..[to]. No I/O — safe to unit test with in-memory fixtures.
     */
    fun summarize(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
    ): DashboardSummary {
        val liveAccounts = accounts.filter { it.archivedAt == null }
        val postingsWithFlag = entries.flatMap { entry ->
            entry.postings.map { PostingWithArchiveFlag(it, entry.archivedAt != null) }
        }

        val accountBalances = liveAccounts.map { account ->
            AccountBalance(
                accountId = account.id,
                accountName = account.name,
                balance = balanceService.calculateBalance(account, postingsWithFlag),
            )
        }

        val totalBalance = accountBalances
            .filter { it.balance.currency == reportingCurrency }
            .fold(Money.zero(reportingCurrency)) { acc, ab -> acc + ab.balance }

        // Debt Mode is out of scope for the dashboard: this call explicitly passes
        // DebtFilter.ALL (instead of relying on isEconomicInPeriod's debt-excluding
        // default) so tagging an entry as debt never silently changes dashboard
        // income/expense/net-savings totals. Any future debt-aware dashboard needs
        // its own explicit design decision, not a default falling through here.
        val periodEconomicEntries = entries.filter { it.isEconomicInPeriod(from, to, reportingCurrency, DebtFilter.ALL) }

        val totalIncome = periodEconomicEntries
            .filter { it.entryType == com.myfinances.ledger.domain.EntryType.INCOME }
            .fold(Money.zero(reportingCurrency)) { acc, entry -> acc + Money(entry.postings.single().amount, reportingCurrency) }

        val totalExpenses = periodEconomicEntries
            .filter { it.entryType == com.myfinances.ledger.domain.EntryType.EXPENSE }
            .fold(Money.zero(reportingCurrency)) { acc, entry -> acc + Money(entry.postings.single().amount.abs(), reportingCurrency) }

        val netSavings = totalIncome - totalExpenses

        // Cash flow: net change across every posting (economic or not) touching a liquid
        // account, in [reportingCurrency], within the period — i.e. actual money movement,
        // not just income/expense classification.
        val liquidAccountIds = liveAccounts.filter { it.isLiquid }.map { it.id }.toSet()
        val cashFlow = entries
            .filter { entry ->
                entry.archivedAt == null &&
                    entry.occurredAt.toLocalDateTime(TimeZone.UTC).date.let { it >= from && it <= to }
            }
            .flatMap { it.postings }
            .filter { it.accountId in liquidAccountIds && it.currency == reportingCurrency }
            .fold(Money.zero(reportingCurrency)) { acc, posting -> acc + Money(posting.amount, reportingCurrency) }

        return DashboardSummary(
            from = from,
            to = to,
            reportingCurrency = reportingCurrency,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            netSavings = netSavings,
            accountBalances = accountBalances,
            totalBalance = totalBalance,
            cashFlow = cashFlow,
        )
    }
}
