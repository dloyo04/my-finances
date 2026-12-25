package com.nomoney.ledger.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * Converts a persisted [AccountEntity] back into the domain [Account] it represents.
 *
 * The opening balance amount is restored from its full-precision string form via
 * `BigDecimal.parseString(...)` — never rounded. [minimumBalance] follows the same
 * flattened-string pattern and is only rebuilt when both its amount and currency
 * columns are non-null.
 */
fun AccountEntity.toDomain(): Account = Account(
    id = id,
    name = name,
    accountType = AccountType.valueOf(accountType),
    currency = CurrencyCode(currencyCode),
    openingBalance = Money(
        amount = BigDecimal.parseString(openingBalanceAmount),
        currency = CurrencyCode(openingBalanceCurrencyCode),
    ),
    openingDate = LocalDate.parse(openingDate),
    archivedAt = archivedAt?.let { Instant.fromEpochMilliseconds(it) },
    v2BankInstitutionId = v2BankInstitutionId,
    v2BankAccountId = v2BankAccountId,
    minimumBalance = minimumBalanceAmount?.let { amount ->
        Money(
            amount = BigDecimal.parseString(amount),
            currency = CurrencyCode(
                requireNotNull(minimumBalanceCurrencyCode) {
                    "minimumBalanceCurrencyCode must be non-null when minimumBalanceAmount is set (account $id)"
                },
            ),
        )
    },
    alertEnabled = alertEnabled,
    warningThresholdRatio = warningThresholdRatio,
    profileId = profileId,
    displayCurrency = displayCurrencyCode?.let(::CurrencyCode),
)

/**
 * Converts a domain [Account] into its Room persistence adapter.
 *
 * The opening balance amount is stored as a full-precision string via
 * `toStringExpanded()` — never rounded or truncated. [minimumBalance] is flattened
 * the same way, storing `null`/`null` for both columns when unset.
 */
fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    name = name,
    accountType = accountType.name,
    currencyCode = currency.value,
    openingBalanceAmount = openingBalance.amount.toStringExpanded(),
    openingBalanceCurrencyCode = openingBalance.currency.value,
    openingDate = openingDate.toString(),
    archivedAt = archivedAt?.toEpochMilliseconds(),
    v2BankInstitutionId = v2BankInstitutionId,
    v2BankAccountId = v2BankAccountId,
    minimumBalanceAmount = minimumBalance?.amount?.toStringExpanded(),
    minimumBalanceCurrencyCode = minimumBalance?.currency?.value,
    alertEnabled = alertEnabled,
    warningThresholdRatio = warningThresholdRatio,
    profileId = profileId,
    displayCurrencyCode = displayCurrency?.value,
)
