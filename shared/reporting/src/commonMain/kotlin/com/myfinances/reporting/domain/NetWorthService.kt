package com.myfinances.reporting.domain

import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.domain.ExchangeRateService
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.BalanceService
import com.myfinances.ledger.domain.DebtFilter
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.PostingWithArchiveFlag
import com.myfinances.ledger.domain.matchesDebtFilter
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.LocalDate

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
     * converted at a guessed rate or silently dropped.
     */
    fun compute(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        quotes: List<ExchangeRateQuote>,
        sourceId: String,
        onDate: LocalDate,
        baseCurrency: CurrencyCode = CurrencyCode("USD"),
        debtFilter: DebtFilter = DebtFilter.EXCLUDE_DEBT,
    ): NetWorthResult {
        val liveAccounts = accounts.filter { it.archivedAt == null }
        val postingsWithFlag = entries
            .filter { it.matchesDebtFilter(debtFilter) }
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

        val total = contributions.fold(Money.zero(baseCurrency)) { acc, contribution -> acc + contribution.amount }

        return NetWorthResult(total = total, contributions = contributions, unpriced = unpriced)
    }
}
