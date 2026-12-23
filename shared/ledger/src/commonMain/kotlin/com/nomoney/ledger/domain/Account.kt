package com.nomoney.ledger.domain

import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

/**
 * An account where money SITS (R-ACC-01, R-ACC-02, R-ACC-07).
 *
 * Invariants:
 *  - [name] must be non-empty and non-blank.
 *  - [openingBalance] must be >= 0 (R-ACC-08).
 *  - [isLiquid] is DERIVED from [accountType]: all types except
 *    [AccountType.CREDIT_CARD_RESERVED] are liquid (R-DSH-01).
 *
 * v2-readiness fields (R-V2-02):
 *  - [v2BankInstitutionId] and [v2BankAccountId] are nullable strings, always null in v1.
 *
 * Balance-alert fields:
 *  - [minimumBalance] is the optional threshold below which the account is CRITICAL; when set,
 *    its currency must equal this account's own currency (no cross-currency minimum).
 *  - [alertEnabled] turns balance alerting on/off for this account.
 *  - [warningThresholdRatio] is the dimensionless multiplier defining how far above
 *    [minimumBalance] the WARNING band extends; must be strictly greater than 1.0.
 *    It is intentionally NOT a monetary value (no `Money`/`BigDecimal` amount is ever
 *    stored, compared, or persisted as `Double`) — it is a user-facing percentage-style
 *    setting (e.g. "warn at 120% of minimum") consumed by [BalanceAlertService], which
 *    converts it to `BigDecimal` via `toString()` (not `fromDouble`) at the point of use
 *    to avoid binary-float rounding noise before it ever touches a `Money` comparison.
 */
data class Account(
    val id: String,
    val name: String,
    val accountType: AccountType,
    val currency: CurrencyCode,
    val openingBalance: Money,
    val openingDate: LocalDate,
    val archivedAt: Instant? = null,
    // v2-readiness fields (R-V2-02)
    val v2BankInstitutionId: String? = null,
    val v2BankAccountId: String? = null,
    // Balance-alert fields
    val minimumBalance: Money? = null,
    val alertEnabled: Boolean = false,
    val warningThresholdRatio: Double = DEFAULT_WARNING_THRESHOLD_RATIO,
    // Workspace/profile partitioning
    val profileId: String = Profile.DEFAULT_PROFILE_ID,
    // Optional persisted display currency preference for account detail/summary views (null = native currency)
    val displayCurrency: CurrencyCode? = null,
) {
    companion object {
        /**
         * Single source of truth for the default [warningThresholdRatio] (warn at 120% of
         * the configured minimum balance). [AccountEntity][com.nomoney.ledger.db.AccountEntity]'s
         * Room `@ColumnInfo(defaultValue = ...)` and `MIGRATION_2_3`'s raw SQL `DEFAULT`
         * clause both reference [DEFAULT_WARNING_THRESHOLD_RATIO_SQL] instead of duplicating
         * the literal, so the value only needs to change in one place.
         */
        const val DEFAULT_WARNING_THRESHOLD_RATIO: Double = 1.20

        /**
         * SQL-string form of [DEFAULT_WARNING_THRESHOLD_RATIO]. Room's `defaultValue`
         * requires a compile-time `String`, and raw migration DDL needs a literal too — kept
         * in sync here rather than duplicated. Must stay exactly `"1.2"` (not `"1.20"`), or
         * the generated schema hash in `shared/ledger/schemas/.../3.json` changes.
         */
        const val DEFAULT_WARNING_THRESHOLD_RATIO_SQL: String = "1.2"
    }

    init {
        require(name.isNotBlank()) { "Account name must not be blank" }
        require(openingBalance.amount >= com.ionspin.kotlin.bignum.decimal.BigDecimal.ZERO) {
            "Opening balance must be >= 0, got ${openingBalance.amount}"
        }
        require(warningThresholdRatio > 1.0) {
            "warningThresholdRatio must be strictly greater than 1.0, got $warningThresholdRatio"
        }
        minimumBalance?.let {
            require(it.currency == currency) {
                "minimumBalance currency ${it.currency} must match account currency $currency"
            }
        }
    }

    /**
     * Whether this account contributes to the dashboard liquid balance.
     * Derived from [accountType]: CREDIT_CARD_RESERVED = false; all others = true.
     */
    val isLiquid: Boolean
        get() = accountType != AccountType.CREDIT_CARD_RESERVED
}
