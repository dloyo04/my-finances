package com.myfinances.reporting.domain

import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.exchange.domain.NoRateAvailableException
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.BalanceService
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
 * repositories and owns no database of its own. [accountRepository], [ledgerEntryRepository],
 * and [exchangeRateQuoteRepository] are read-only ports supplied via constructor; [summarize]
 * is the pure, I/O-free aggregation step, unit-testable directly without a database (mirrors
 * `ExchangeRateService`'s pattern).
 */
class DashboardService(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
    private val balanceService: BalanceService = BalanceService(),
    private val exchangeRateService: ExchangeRateService = ExchangeRateService(),
) {

    /**
     * Builds the full dashboard snapshot for [from]..[to], in [reportingCurrency].
     *
     * Entries/balances in a different currency are converted using rates from [sourceId].
     */
    suspend fun getDashboardSummary(
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
        sourceId: String,
    ): DashboardSummary {
        val accounts = accountRepository.getAll().first()
        val entries = ledgerEntryRepository.getAll().first()
        val quotes = exchangeRateQuoteRepository.getAllQuotes().first()
        return summarize(accounts, entries, from, to, reportingCurrency, quotes, sourceId)
    }

    /**
     * Pure aggregation: given already-fetched [accounts], [entries], and [quotes], derives the
     * dashboard snapshot for [from]..[to]. No I/O — safe to unit test with in-memory fixtures.
     *
     * Entries/balances denominated in another currency are converted into [reportingCurrency]
     * via [ExchangeRateService.convert] (using [sourceId] and each item's own date). When no
     * quote is available for a given pair/date, that entry or account balance is excluded from
     * the affected total and its id is recorded in [DashboardSummary.skippedEntryIds] /
     * [DashboardSummary.skippedAccountIds] — never silently zeroed, never crashes the report.
     */
    fun summarize(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        from: LocalDate,
        to: LocalDate,
        reportingCurrency: CurrencyCode,
        quotes: List<ExchangeRateQuote> = emptyList(),
        sourceId: String = "",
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

        val skippedAccountIds = mutableListOf<String>()
        val totalBalance = accountBalances.fold(Money.zero(reportingCurrency)) { acc, ab ->
            val converted = convertOrTrack(ab.balance, reportingCurrency, quotes, sourceId, to) { skippedAccountIds += ab.accountId }
            if (converted != null) acc + converted else acc
        }

        val periodEconomicEntries = entries.filter { entry ->
            entry.archivedAt == null &&
                entry.isEconomicEvent &&
                entry.occurredAt.toLocalDateTime(TimeZone.UTC).date.let { it >= from && it <= to }
        }

        val skippedEntryIds = mutableListOf<String>()

        val totalIncome = periodEconomicEntries
            .filter { it.entryType == com.myfinances.ledger.domain.EntryType.INCOME }
            .fold(Money.zero(reportingCurrency)) { acc, entry ->
                val posting = entry.postings.single()
                val converted = convertOrTrack(
                    Money(posting.amount, posting.currency),
                    reportingCurrency,
                    quotes,
                    sourceId,
                    entry.occurredAt.toLocalDateTime(TimeZone.UTC).date,
                ) { skippedEntryIds += entry.id }
                if (converted != null) acc + converted else acc
            }

        val totalExpenses = periodEconomicEntries
            .filter { it.entryType == com.myfinances.ledger.domain.EntryType.EXPENSE }
            .fold(Money.zero(reportingCurrency)) { acc, entry ->
                val posting = entry.postings.single()
                val converted = convertOrTrack(
                    Money(posting.amount.abs(), posting.currency),
                    reportingCurrency,
                    quotes,
                    sourceId,
                    entry.occurredAt.toLocalDateTime(TimeZone.UTC).date,
                ) { skippedEntryIds += entry.id }
                if (converted != null) acc + converted else acc
            }

        val netSavings = totalIncome - totalExpenses

        // Cash flow: net change across every posting (economic or not) touching a liquid
        // account, converted into [reportingCurrency], within the period — i.e. actual money
        // movement, not just income/expense classification.
        val liquidAccountIds = liveAccounts.filter { it.isLiquid }.map { it.id }.toSet()
        val cashFlow = entries
            .filter { entry ->
                entry.archivedAt == null &&
                    entry.occurredAt.toLocalDateTime(TimeZone.UTC).date.let { it >= from && it <= to }
            }
            .flatMap { entry -> entry.postings.map { entry to it } }
            .filter { (_, posting) -> posting.accountId in liquidAccountIds }
            .fold(Money.zero(reportingCurrency)) { acc, (entry, posting) ->
                val converted = convertOrTrack(
                    Money(posting.amount, posting.currency),
                    reportingCurrency,
                    quotes,
                    sourceId,
                    entry.occurredAt.toLocalDateTime(TimeZone.UTC).date,
                ) { skippedEntryIds += entry.id }
                if (converted != null) acc + converted else acc
            }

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
            skippedEntryIds = skippedEntryIds.distinct(),
            skippedAccountIds = skippedAccountIds.distinct(),
        )
    }

    /**
     * Returns [money] converted to [targetCurrency] on [onDate], or `null` (invoking
     * [onMissingRate]) if [money] is already in [targetCurrency] but no quote exists to convert
     * it. Pure — no logging side effects; [onMissingRate] only mutates a caller-owned tracking
     * list.
     */
    private fun convertOrTrack(
        money: Money,
        targetCurrency: CurrencyCode,
        quotes: List<ExchangeRateQuote>,
        sourceId: String,
        onDate: LocalDate,
        onMissingRate: () -> Unit,
    ): Money? {
        if (money.currency == targetCurrency) return money
        return try {
            exchangeRateService.convert(quotes, money, targetCurrency, sourceId, onDate)
        } catch (e: NoRateAvailableException) {
            onMissingRate()
            null
        }
    }
}
