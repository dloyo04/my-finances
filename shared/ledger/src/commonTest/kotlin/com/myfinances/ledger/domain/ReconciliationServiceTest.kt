package com.myfinances.ledger.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReconciliationServiceTest {

    private val usd = CurrencyCode("USD")
    private val now = Instant.fromEpochSeconds(1_700_000_000L)
    private val openingDate = LocalDate(2024, 1, 1)

    private val account = Account(
        id = "acc-1",
        name = "Wallet",
        accountType = AccountType.CASH,
        currency = usd,
        openingBalance = Money.zero(usd),
        openingDate = openingDate,
    )

    private val balanceService = BalanceService()
    private val reconciliationService = ReconciliationService(balanceService)

    // REC-S1: zero discrepancy => NoAdjustmentNeeded
    @Test
    fun `zero drift returns NoAdjustmentNeeded (REC-S1)`() {
        val derived = money(5000)
        val real = money(5000)
        val result = reconciliationService.reconcile(account, real, derived, now)
        assertIs<ReconciliationResult.NoAdjustmentNeeded>(result)
    }

    // REC-S2: positive discrepancy => +posting
    @Test
    fun `positive drift returns AdjustmentEntry with positive posting (REC-S2)`() {
        val derived = money(4800)
        val real = money(5000)
        val result = reconciliationService.reconcile(account, real, derived, now)
        val adj = assertIs<ReconciliationResult.AdjustmentEntry>(result)
        // drift = 5000 - 4800 = 200
        assertEquals(money(200), adj.drift)
    }

    // REC-S3: negative discrepancy => -posting
    @Test
    fun `negative drift returns AdjustmentEntry with negative posting (REC-S3)`() {
        val derived = money(5200)
        val real = money(5000)
        val result = reconciliationService.reconcile(account, real, derived, now)
        val adj = assertIs<ReconciliationResult.AdjustmentEntry>(result)
        // drift = 5000 - 5200 = -200
        assertEquals(money(-200), adj.drift)
    }

    // Post-condition: derived balance after applying adjustment == realBalance (R6, R-REC-07)
    @Test
    fun `applying adjustment posting makes derivedBalance equal realBalance (positive drift)`() {
        val existingPostings = listOf(
            PostingWithArchiveFlag(
                Posting("p1", "e1", account.id, BigDecimal.fromInt(4800), usd),
                entryIsArchived = false,
            ),
        )
        val derived = balanceService.calculateBalance(account, existingPostings)
        val real = money(5000)
        val result = reconciliationService.reconcile(account, real, derived, now)
        val adj = assertIs<ReconciliationResult.AdjustmentEntry>(result)

        // Apply the adjustment posting to the running total
        val newPostings = existingPostings + PostingWithArchiveFlag(
            adj.posting,
            entryIsArchived = false,
        )
        val newBalance = balanceService.calculateBalance(account, newPostings)
        assertEquals(real, newBalance)
    }

    @Test
    fun `applying adjustment posting makes derivedBalance equal realBalance (negative drift)`() {
        val existingPostings = listOf(
            PostingWithArchiveFlag(
                Posting("p1", "e1", account.id, BigDecimal.fromInt(5200), usd),
                entryIsArchived = false,
            ),
        )
        val derived = balanceService.calculateBalance(account, existingPostings)
        val real = money(5000)
        val result = reconciliationService.reconcile(account, real, derived, now)
        val adj = assertIs<ReconciliationResult.AdjustmentEntry>(result)

        val newPostings = existingPostings + PostingWithArchiveFlag(
            adj.posting,
            entryIsArchived = false,
        )
        val newBalance = balanceService.calculateBalance(account, newPostings)
        assertEquals(real, newBalance)
    }

    // Adjustment LedgerEntry invariants (R-TXN-05, R4, R-REC-06)
    @Test
    fun `adjustment entry has ADJUSTMENT type`() {
        val adj = getAdjustment(derived = money(4800), real = money(5000))
        assertEquals(EntryType.ADJUSTMENT, adj.entry.entryType)
    }

    @Test
    fun `adjustment entry has no categoryId (R-TXN-07)`() {
        val adj = getAdjustment(derived = money(4800), real = money(5000))
        assertNull(adj.entry.categoryId)
    }

    @Test
    fun `adjustment entry isEconomicEvent is false (R4)`() {
        val adj = getAdjustment(derived = money(4800), real = money(5000))
        assertTrue(!adj.entry.isEconomicEvent)
    }

    @Test
    fun `adjustment entry sourceOfEntry is ADJUSTMENT`() {
        val adj = getAdjustment(derived = money(4800), real = money(5000))
        assertEquals(SourceOfEntry.ADJUSTMENT, adj.entry.sourceOfEntry)
    }

    @Test
    fun `adjustment posting references correct account`() {
        val adj = getAdjustment(derived = money(4800), real = money(5000))
        assertEquals(account.id, adj.posting.accountId)
    }

    @Test
    fun `adjustment posting amount equals drift`() {
        val adj = getAdjustment(derived = money(4800), real = money(5000))
        // drift = 200
        assertEquals(BigDecimal.fromInt(200), adj.posting.amount)
    }

    // Service is pure: no I/O calls (verified by running in pure commonTest context)

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun money(amount: Int) = Money(BigDecimal.fromInt(amount), usd)

    private fun getAdjustment(derived: Money, real: Money): ReconciliationResult.AdjustmentEntry {
        val result = reconciliationService.reconcile(account, real, derived, now)
        return assertIs<ReconciliationResult.AdjustmentEntry>(result)
    }

    @Test
    fun `reconcile uses provided idFactory for entry and posting IDs`() {
        var callCount = 0
        val ids = listOf("custom-entry-id", "custom-posting-id")
        val idFactory = { ids[callCount++] }

        val result = reconciliationService.reconcile(
            account = account,
            realBalance = money(5000),
            derivedBalance = money(4800),
            at = now,
            idFactory = idFactory
        )
        val adj = assertIs<ReconciliationResult.AdjustmentEntry>(result)
        assertEquals("custom-entry-id", adj.entry.id)
        assertEquals("custom-posting-id", adj.posting.id)
        assertEquals("custom-entry-id", adj.posting.ledgerEntryId)
    }

    @Test
    fun `reconcile generates unique default IDs`() {
        val result = reconciliationService.reconcile(
            account = account,
            realBalance = money(5000),
            derivedBalance = money(4800),
            at = now
        )
        val adj = assertIs<ReconciliationResult.AdjustmentEntry>(result)
        assertTrue(adj.entry.id.isNotBlank())
        assertTrue(adj.posting.id.isNotBlank())
        assertEquals(adj.entry.id, adj.posting.ledgerEntryId)
        assertTrue(adj.entry.id != adj.posting.id, "Expected unique IDs for entry and posting")
    }
}
