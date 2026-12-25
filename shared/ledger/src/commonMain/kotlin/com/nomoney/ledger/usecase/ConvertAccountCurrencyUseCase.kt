package com.nomoney.ledger.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * Safely converts an account's currency without mutating historical postings:
 * creates a new account in [targetCurrency] and transfers the ENTIRE positive
 * balance from [sourceAccountId] using a confirmed conversion rate/destination
 * amount, leaving the original account at zero with its full history intact.
 */
class ConvertAccountCurrencyUseCase(
    private val accountRepository: AccountRepository,
    private val ledgerEntryRepository: LedgerEntryRepository,
    private val balanceService: BalanceService,
    private val createAccountUseCase: CreateAccountUseCase,
    private val createTransferUseCase: CreateTransferUseCase,
) {
    sealed class Result {
        data class Converted(
            val newAccount: Account,
            val transferredSourceAmount: Money,
            val receivedDestinationAmount: Money,
        ) : Result()

        data object AccountNotFound : Result()
        data object BlankName : Result()
        data object SameCurrency : Result()
        data object NonPositiveBalance : Result()
        data object InvalidConversion : Result()
    }

    suspend operator fun invoke(
        sourceAccountId: String,
        newAccountId: String,
        newAccountName: String,
        targetCurrency: CurrencyCode,
        confirmedRate: BigDecimal,
        destinationAmount: Money,
        transferId: String,
        sourcePostingId: String,
        destinationPostingId: String,
        openingDate: LocalDate,
        occurredAt: Instant,
    ): Result {
        val trimmedName = newAccountName.trim()
        if (trimmedName.isEmpty()) return Result.BlankName

        val source = accountRepository.getById(sourceAccountId) ?: return Result.AccountNotFound
        if (source.currency == targetCurrency) return Result.SameCurrency
        if (confirmedRate.compareTo(BigDecimal.ZERO) <= 0 ||
            destinationAmount.amount.compareTo(BigDecimal.ZERO) <= 0 ||
            destinationAmount.currency != targetCurrency
        ) {
            return Result.InvalidConversion
        }

        val entries = ledgerEntryRepository.getAll().first()
        val postings = entries.flatMap { entry ->
            val archived = entry.archivedAt != null
            entry.postings.map { PostingWithArchiveFlag(posting = it, entryIsArchived = archived) }
        }
        val currentBalance = balanceService.calculateBalance(source, postings)
        if (currentBalance.amount.compareTo(BigDecimal.ZERO) <= 0) {
            return Result.NonPositiveBalance
        }

        val newAccount = Account(
            id = newAccountId,
            name = trimmedName,
            accountType = source.accountType,
            currency = targetCurrency,
            openingBalance = Money.zero(targetCurrency),
            openingDate = openingDate,
            profileId = source.profileId,
        )
        createAccountUseCase(newAccount)

        val transferResult = createTransferUseCase(
            TransferRequest(
                id = transferId,
                sourceAccountId = source.id,
                destinationAccountId = newAccount.id,
                sourceAmount = currentBalance,
                destinationCurrency = targetCurrency,
                destinationAmount = destinationAmount,
                rate = confirmedRate,
                occurredAt = occurredAt,
                payee = "${source.name} → $trimmedName",
                note = "Conversión de cuenta (${source.currency.value} → ${targetCurrency.value} @ ${confirmedRate.toStringExpanded()})",
                sourcePostingId = sourcePostingId,
                destinationPostingId = destinationPostingId,
            ),
        )
        return when (transferResult) {
            is CreateTransferResult.Created -> Result.Converted(
                newAccount = newAccount,
                transferredSourceAmount = currentBalance,
                receivedDestinationAmount = destinationAmount,
            )
            else -> Result.InvalidConversion
        }
    }
}
