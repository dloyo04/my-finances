package com.nomoney.reporting.domain

import com.nomoney.exchange.domain.ExchangeRateQuote
import com.nomoney.exchange.domain.ExchangeRateService
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.domain.matchesDebtFilter
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Pure domain service that consolidates every live account's balance into net worth.
 *
 * Mirrors [DashboardService]'s pattern: no I/O, no direct reach into `:shared:exchange`'s
 * persistence layer. Quotes, the rate source, and the as-of date are supplied by the caller
 * so this service stays a function of its inputs.
 */
class NetWorthService(
    private val balanceService: BalanceService = BalanceService(),
    private val exchangeRateService: ExchangeRateService = ExchangeRateService(),
) {

    /**
     * Computes net worth as of [onDate] in [baseCurrency].
     *
     * Archived accounts never contribute. Entries are filtered by [debtFilter] before their
     * postings feed balance derivation — under the default [DebtFilter.EXCLUDE_DEBT], entries
     * with a non-null [LedgerEntry.debtInfo] are excluded from every account's balance; an
     * entry with `debtInfo == null` is always treated as included except under
     * [DebtFilter.ONLY_DEBT] (backward compatible with historical, non-debt entries). An
     * account whose currency has no quote for [sourceId] on or before [onDate] is excluded
     * from [NetWorthResult.total] and listed in [NetWorthResult.unpriced] instead of being
     * converted at a guessed rate or silently dropped. Supplied movements explicitly link
     * entries to commitments: their live postings count as cash even when legacy debt filtering
     * excludes debt markers. Archived or future linked entries do not contribute to positions
     * or cash. Missing linked entries are rejected. Only positions in the base currency adjust
     * the total; other currencies are returned separately without conversion.
     */
    fun compute(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        quotes: List<ExchangeRateQuote>,
        sourceId: String,
        onDate: LocalDate,
        baseCurrency: CurrencyCode = CurrencyCode("USD"),
        debtFilter: DebtFilter = DebtFilter.EXCLUDE_DEBT,
        commitments: List<DebtCommitment> = emptyList(),
        movements: List<DebtMovement> = emptyList(),
    ): NetWorthResult {
        // Validate even archived movements rather than allowing malformed inputs to disappear.
        DebtPositionService().summarize(commitments, movements)
        require(movements.isEmpty() || entries.map { it.id }.distinct().size == entries.size) { "Entry ids must be unique" }
        val entriesById = entries.associateBy { it.id }
        require(movements.all { it.ledgerEntryId in entriesById }) { "Every movement must have a supplied ledger entry" }
        val linkedIds = movements.map { it.ledgerEntryId }.toSet()
        val activeLinkedIds = linkedIds.filterTo(mutableSetOf()) { id ->
            val entry = entriesById.getValue(id)
            entry.archivedAt == null && entry.occurredAt.toLocalDateTime(TimeZone.UTC).date <= onDate
        }
        val debtPositions = DebtPositionService().summarize(commitments, movements.filter { it.ledgerEntryId in activeLinkedIds })
        val liveAccounts = accounts.filter { it.archivedAt == null }
        val postingsWithFlag = entries
            .filter { if (it.id in linkedIds) it.id in activeLinkedIds else it.matchesDebtFilter(debtFilter) }
            .flatMap { entry ->
                entry.postings.map { PostingWithArchiveFlag(it, entry.archivedAt != null) }
            }

        val contributions = mutableListOf<AccountContribution>()
        val unpriced = mutableListOf<UnpricedAccount>()

        for (account in liveAccounts) {
            val balance = balanceService.calculateBalance(account, postingsWithFlag)
            if (balance.currency == baseCurrency) {
                contributions += AccountContribution(account.id, account.name, balance)
                continue
            }

            val rate = exchangeRateService.rateOn(quotes, sourceId, balance.currency, baseCurrency, onDate)
            if (rate == null) {
                unpriced += UnpricedAccount(account.id, account.name, balance.currency)
            } else {
                val converted = exchangeRateService.convert(quotes, balance, baseCurrency, sourceId, onDate)
                contributions += AccountContribution(account.id, account.name, converted)
            }
        }

        val cashTotal = contributions.fold(Money.zero(baseCurrency)) { acc, contribution -> acc + contribution.amount }
        val baseDebt = debtPositions[baseCurrency]
        val total = if (baseDebt == null) cashTotal else
            cashTotal + baseDebt.receivables + baseDebt.receivableCredits - baseDebt.payables - baseDebt.payableCredits

        return NetWorthResult(total = total, contributions = contributions, unpriced = unpriced, cashTotal = cashTotal, debtPositions = debtPositions)
    }
}
