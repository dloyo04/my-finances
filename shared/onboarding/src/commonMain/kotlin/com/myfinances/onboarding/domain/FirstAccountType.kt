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
 * All four of the ledger's kinds, not a subset. That WAS two — CASH/BANK only, on the
 * reasoning that SAVINGS/CREDIT_CARD needed a screen with room to explain them — until the
 * reference design (`AccountEdit.dc.html`) turned out to already show all four in first-run
 * account creation, no explanation needed beyond the label and icon a type picker already
 * carries. The gap this enum exists to hold (translate the ledger's vocabulary at the one
 * boundary that meets it) stays the same; only which values cross it changed.
 */
enum class FirstAccountType {
    /** Money on hand. The only kind that needs no institution behind it. */
    CASH,

    /** A checking or everyday account at a bank. */
    BANK,

    /** A savings account — still liquid, still counted in the dashboard balance. */
    SAVINGS,

    /** Reserved for v1.2 liability semantics; a plain running-balance account until then. */
    CREDIT_CARD,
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
    FirstAccountType.SAVINGS -> AccountType.SAVINGS
    FirstAccountType.CREDIT_CARD -> AccountType.CREDIT_CARD_RESERVED
}
