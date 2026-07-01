package com.myfinances.ledger.db

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * Converts a persisted [AccountEntity] back into the domain [Account] it represents.
 *
 * The opening balance amount is restored from its full-precision string form via
 * `BigDecimal.parseString(...)` — never rounded.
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
)

/**
 * Converts a domain [Account] into its Room persistence adapter.
 *
 * The opening balance amount is stored as a full-precision string via
 * `toStringExpanded()` — never rounded or truncated.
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
)
