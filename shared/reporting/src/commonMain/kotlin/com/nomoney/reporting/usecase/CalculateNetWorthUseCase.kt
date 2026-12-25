package com.nomoney.reporting.usecase

import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.ledger.domain.ActiveProfileConfig
import com.nomoney.ledger.domain.DebtCommitment
import com.nomoney.ledger.domain.DebtMovement
import com.nomoney.ledger.domain.DebtFilter
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.DebtRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.reporting.domain.NetWorthResult
import com.nomoney.reporting.domain.NetWorthService
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * I/O wrapper around [NetWorthService]: fetches accounts, ledger entries, and exchange-rate
 * quotes, then delegates to the pure calculation. Mirrors [com.nomoney.exchange.usecase.ConvertMoneyUseCase]'s
 * fetch-then-delegate shape.
 */
class CalculateNetWorthUseCase(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val exchangeRateQuoteRepository: ExchangeRateQuoteRepository,
    private val netWorthService: NetWorthService = NetWorthService(),
    private val debtRepository: DebtRepository? = null,
    private val activeProfileConfig: ActiveProfileConfig = ActiveProfileConfig(initialProfileId = null),
) {

    suspend operator fun invoke(
        sourceId: String,
        onDate: LocalDate,
        baseCurrency: CurrencyCode = CurrencyCode("USD"),
        debtFilter: DebtFilter = DebtFilter.EXCLUDE_DEBT,
        commitments: List<DebtCommitment> = emptyList(),
        movements: List<DebtMovement> = emptyList(),
    ): NetWorthResult {
        val activeProfileId = activeProfileConfig.activeProfileId
        val allAccounts = accountRepository.getAll().first()
        val allEntries = ledgerEntryRepository.getAll().first()
        val quotes = exchangeRateQuoteRepository.getAllQuotes().first()

        val accounts = if (activeProfileId == null) {
            allAccounts
        } else {
            allAccounts.filter { it.profileId == activeProfileId }
        }
        val entries = if (activeProfileId == null) {
            allEntries
        } else {
            val allowedAccountIds = accounts.map { it.id }.toSet()
            allEntries.filter { entry -> entry.postings.any { it.accountId in allowedAccountIds } }
        }

        val (resolvedCommitments, resolvedMovements) =
            if (commitments.isEmpty() && movements.isEmpty() && debtRepository != null) {
                val records = debtRepository.observe(activeProfileId).first()
                records.map { it.commitment } to records.flatMap { r -> r.links.map { it.movement } }
            } else {
                commitments to movements
            }

        return netWorthService.compute(
            accounts = accounts,
            entries = entries,
            quotes = quotes,
            sourceId = sourceId,
            onDate = onDate,
            baseCurrency = baseCurrency,
            debtFilter = debtFilter,
            commitments = resolvedCommitments,
            movements = resolvedMovements,
        )
    }
}
