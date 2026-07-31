package com.myfinances.onboarding.domain

import com.myfinances.ledger.domain.AccountType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
    fun `cash and bank keep their meaning across the boundary`() {
        // Pinned by name, not by ordinal. Two enums that happen to be declared in the
        // same order today would map correctly by accident, and then diverge the first
        // time either one gains a value in the middle.
        assertEquals(AccountType.CASH, FirstAccountType.CASH.toLedgerType())
        assertEquals(AccountType.BANK, FirstAccountType.BANK.toLedgerType())
    }

    @Test
    fun `the first-run vocabulary is deliberately smaller than the ledger's`() {
        // Onboarding asks one question on a first-run screen; the ledger models every
        // account the app will ever hold. If these ever match in size, someone has been
        // mirroring the ledger's enum into onboarding instead of deciding what a
        // first-time user should be offered.
        //
        // Measured AGAINST the ledger rather than against a literal: a hardcoded `2`
        // stays green in exactly the case this test is named for — the ledger shrinking
        // to match — and turns red for a legitimate third first-run type.
        assertTrue(
            FirstAccountType.entries.size < AccountType.entries.size,
            "first-run offers ${FirstAccountType.entries.size} of the ledger's ${AccountType.entries.size}",
        )
    }
}
