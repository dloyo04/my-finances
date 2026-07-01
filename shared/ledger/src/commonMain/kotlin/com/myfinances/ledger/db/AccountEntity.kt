package com.myfinances.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence adapter for [com.myfinances.ledger.domain.Account].
 *
 * Monetary and decimal values are stored as full-precision strings and restored via
 * `BigDecimal.parseString(...)` in the repository mapper — never rounded or truncated.
 * Instants are stored as epoch milliseconds; dates are stored as ISO-8601 strings.
 *
 * The v2-readiness bank-linking fields are nullable and always null in v1.
 */
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val accountType: String,
    val currencyCode: String,
    val openingBalanceAmount: String,
    val openingBalanceCurrencyCode: String,
    val openingDate: String,
    val archivedAt: Long?,
    @ColumnInfo(name = "v2_bank_institution_id") val v2BankInstitutionId: String?,
    @ColumnInfo(name = "v2_bank_account_id") val v2BankAccountId: String?,
)
