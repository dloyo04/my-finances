package com.myfinances.reporting.usecase

import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.NetWorthResult
import com.myfinances.reporting.domain.NetWorthService
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * I/O wrapper around [NetWorthService]: fetches accounts, ledger entries, and exchange-rate
 * quotes, then delegates to the pure calculation. Mirrors [com.myfinances.exchange.usecase.ConvertMoneyUseCase]'s
 * fetch-then-delegate shape.
 */
class CalculateNetWorthUseCase(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
    private val netWorthService: NetWorthService = NetWorthService(),
) {

    suspend operator fun invoke(
        sourceId: String,
        onDate: LocalDate,
        baseCurrency: CurrencyCode = CurrencyCode("USD"),
        includeOpenDebts: Boolean = false,
        openDebtContributions: List<Money> = emptyList(),
    ): NetWorthResult {
        val accounts = accountRepository.getAll().first()
        val entries = ledgerEntryRepository.getAll().first()
        val quotes = exchangeRateQuoteRepository.getAllQuotes().first()

        return netWorthService.compute(
            accounts = accounts,
            entries = entries,
            quotes = quotes,
            sourceId = sourceId,
            onDate = onDate,
            baseCurrency = baseCurrency,
            includeOpenDebts = includeOpenDebts,
            openDebtContributions = openDebtContributions,
        )
    }
}
