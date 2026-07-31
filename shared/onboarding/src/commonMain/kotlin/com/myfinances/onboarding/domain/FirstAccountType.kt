package com.myfinances.onboarding.domain

import com.myfinances.ledger.domain.AccountType

/**
 * The account kinds a first-run wizard offers.
 *
 * Onboarding's own vocabulary, not a re-export of the ledger's. `:shared:ledger` is an
 * `implementation` dependency of this module — Gradle deliberately does not hand it to
 * whoever depends on onboarding — so a public constructor asking for
 * `ledger.domain.AccountType` would demand a type the consumer was never given. It
 * compiled only because the single caller happened to declare `:shared:ledger` itself;
 * the second consumer would have hit an unresolved reference in a file it never touched.
 *
 * Two values, not the ledger's four. That gap is the whole point: the ledger models every
 * account the app will ever hold, while this asks the one question a first-time user can
 * actually answer before they have seen anything. SAVINGS and CREDIT_CARD_RESERVED are
 * reachable from the account screens once the app is open — where there is room to explain
 * what they mean.
 */
enum class FirstAccountType {
    /** Money on hand. The only kind that needs no institution behind it. */
    CASH,

    /** A checking or everyday account at a bank. */
    BANK,
}

/**
 * Translates into the ledger's vocabulary at the boundary.
 *
 * An exhaustive `when` with no `else`, deliberately: a value added to
 * [FirstAccountType] without a decision about what it means to the ledger must break the
 * build, not fall through to a default that files the user's account under the wrong type.
 */
internal fun FirstAccountType.toLedgerType(): AccountType = when (this) {
    FirstAccountType.CASH -> AccountType.CASH
    FirstAccountType.BANK -> AccountType.BANK
}
