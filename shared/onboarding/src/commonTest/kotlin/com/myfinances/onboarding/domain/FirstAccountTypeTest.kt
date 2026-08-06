package com.myfinances.onboarding.domain

import com.myfinances.ledger.domain.AccountType
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Onboarding's own account-type vocabulary, and its translation into the ledger's.
 *
 * The point of the separate enum is that `:shared:ledger` is an `implementation`
 * dependency here — deliberately not propagated to whoever uses this module. A public
 * constructor that asked for `ledger.domain.AccountType` would demand a type Gradle
 * promised not to hand over, and only compiled because the one caller happened to
 * declare `:shared:ledger` itself.
 *
 * These tests exist because the translation is the seam where that boundary is either
 * honoured or silently broken.
 */
class FirstAccountTypeTest {

    @Test
    fun `no two first-run types collapse onto the same ledger type`() {
        // A translation that maps two distinct choices onto one is a choice the user
        // made and the app discarded.
        val translated = FirstAccountType.entries.map { it.toLedgerType() }

        assertEquals(translated.size, translated.toSet().size, "collapsed mapping: $translated")
    }

    @Test
    fun `every first-run type keeps its meaning across the boundary`() {
        // Pinned by name, not by ordinal. Two enums that happen to be declared in the
        // same order today would map correctly by accident, and then diverge the first
        // time either one gains a value in the middle.
        assertEquals(AccountType.CASH, FirstAccountType.CASH.toLedgerType())
        assertEquals(AccountType.BANK, FirstAccountType.BANK.toLedgerType())
        assertEquals(AccountType.SAVINGS, FirstAccountType.SAVINGS.toLedgerType())
        assertEquals(AccountType.CREDIT_CARD_RESERVED, FirstAccountType.CREDIT_CARD.toLedgerType())
    }

    @Test
    fun `the first-run vocabulary now matches the ledger's one for one`() {
        // This inverts what this file used to pin: onboarding offered only CASH/BANK
        // on the reasoning that SAVINGS/CREDIT_CARD needed a screen with room to
        // explain them. The reference design (`AccountEdit.dc.html`) turned out to
        // already show all four in first-run account creation, no explanation beyond
        // the label and icon a type picker already carries — so the gap this test
        // used to require is gone on purpose, not by accident.
        assertEquals(
            AccountType.entries.size,
            FirstAccountType.entries.size,
            "first-run offers ${FirstAccountType.entries.size} of the ledger's ${AccountType.entries.size}",
        )
    }
}
