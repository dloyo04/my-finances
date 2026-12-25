package com.nomoney.ledger.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.Profile

/**
 * Room persistence adapter for [com.nomoney.ledger.domain.Account].
 *
 * Monetary and decimal values are stored as full-precision strings and restored via
 * `BigDecimal.parseString(...)` in the repository mapper — never rounded or truncated.
 * Instants are stored as epoch milliseconds; dates are stored as ISO-8601 strings.
 *
 * The v2-readiness bank-linking fields are nullable and always null in v1.
 *
 * The balance-alert fields ([minimumBalanceAmount], [minimumBalanceCurrencyCode],
 * [alertEnabled], [warningThresholdRatio]) were added in schema version 3 and default to an
 * unset/disabled state so every pre-existing row stays valid after migration.
 */
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "account_type") val accountType: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "opening_balance_amount") val openingBalanceAmount: String,
    @ColumnInfo(name = "opening_balance_currency_code") val openingBalanceCurrencyCode: String,
    @ColumnInfo(name = "opening_date") val openingDate: String,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "v2_bank_institution_id") val v2BankInstitutionId: String?,
    @ColumnInfo(name = "v2_bank_account_id") val v2BankAccountId: String?,
    @ColumnInfo(name = "minimum_balance_amount") val minimumBalanceAmount: String? = null,
    @ColumnInfo(name = "minimum_balance_currency_code") val minimumBalanceCurrencyCode: String? = null,
    @ColumnInfo(name = "alert_enabled", defaultValue = "0") val alertEnabled: Boolean = false,
    @ColumnInfo(
        name = "warning_threshold_ratio",
        defaultValue = Account.DEFAULT_WARNING_THRESHOLD_RATIO_SQL,
    ) val warningThresholdRatio: Double = Account.DEFAULT_WARNING_THRESHOLD_RATIO,
    @ColumnInfo(
        name = "profile_id",
        defaultValue = "'${Profile.DEFAULT_PROFILE_ID}'",
    ) val profileId: String = Profile.DEFAULT_PROFILE_ID,
    @ColumnInfo(name = "display_currency_code") val displayCurrencyCode: String? = null,
)
