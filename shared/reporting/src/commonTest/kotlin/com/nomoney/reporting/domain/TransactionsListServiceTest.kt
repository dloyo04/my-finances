package com.nomoney.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.CategoryAllocation
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ledger.domain.DebtInfo
import com.nomoney.ledger.domain.DebtStatus
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.ReconciliationStatus
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class TransactionsListServiceTest {

    private val usd = CurrencyCode("USD")
    private val service = TransactionsListService()

    private fun account(id: String, name: String) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = usd,
        openingBalance = Money(BigDecimal.ZERO, usd),
        openingDate = kotlinx.datetime.LocalDate(2025, 1, 1),
    )

    private fun category(id: String, name: String) = Category(id = id, name = name, kind = CategoryKind.EXPENSE)

    private fun posting(id: String, entryId: String, accountId: String, amount: String) = Posting(
        id = id,
        ledgerEntryId = entryId,
        accountId = accountId,
        amount = BigDecimal.parseString(amount),
        currency = usd,
    )

    @Test
    fun `transfer projects distinct account identities even when names match`() {
        val entry = LedgerEntry(
            id = "transfer",
            entryType = EntryType.TRANSFER,
            postings = listOf(posting("p2", "transfer", "b", "10"), posting("p1", "transfer", "a", "-10")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        )
        val item = service.build(listOf(entry), listOf(account("a", "Bank"), account("b", "Bank")), emptyList()).single()
        assertEquals(setOf(TransactionAccount("a", "Bank"), TransactionAccount("b", "Bank")), item.accounts.toSet())
    }

    @Test
    fun `categorized entry resolves its category and account names`() {
        val entry = LedgerEntry(
            id = "e1",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p1", "e1", "acc-1", "-50")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            categoryId = "cat-1",
        )

        val items = service.build(
            entries = listOf(entry),
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = listOf(category("cat-1", "Groceries")),
        )

        val subtitle = items.single().subtitle
        assertIs<TransactionSubtitle.Categorized>(subtitle)
        assertEquals("Groceries", subtitle.categoryName)
        assertEquals("Efectivo", subtitle.accountName)
    }

    @Test
    fun `transfer subtitle derives from and to accounts by posting sign not row order`() {
        val entry = LedgerEntry(
            id = "e2",
            entryType = EntryType.TRANSFER,
            postings = listOf(
                // credit leg listed FIRST to prove the mapping follows sign, not order
                posting("p2", "e2", "acc-to", "100"),
                posting("p1", "e2", "acc-from", "-100"),
            ),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        )

        val items = service.build(
            entries = listOf(entry),
            accounts = listOf(account("acc-from", "Efectivo"), account("acc-to", "Banco")),
            categories = emptyList(),
        )

        val subtitle = items.single().subtitle
        assertIs<TransactionSubtitle.Transfer>(subtitle)
        assertEquals("Efectivo", subtitle.fromAccountName)
        assertEquals("Banco", subtitle.toAccountName)
    }

    @Test
    fun `split entry gets the fixed generic subtitle carrying only the account name`() {
        val entry = LedgerEntry(
            id = "e3",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p3", "e3", "acc-1", "-80")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            categoryAllocations = listOf(
                CategoryAllocation(categoryId = "cat-1", amount = Money(BigDecimal.parseString("30"), usd)),
                CategoryAllocation(categoryId = "cat-2", amount = Money(BigDecimal.parseString("50"), usd)),
            ),
        )

        val items = service.build(
            entries = listOf(entry),
            accounts = listOf(account("acc-1", "Banco")),
            categories = listOf(category("cat-1", "Groceries"), category("cat-2", "Transport")),
        )

        assertEquals(TransactionSubtitle.Split(accountName = "Banco"), items.single().subtitle)
    }

    @Test
    fun `uncategorized entry carries the account name with no category`() {
        val entry = LedgerEntry(
            id = "e4",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p4", "e4", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        )

        val items = service.build(
            entries = listOf(entry),
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = emptyList(),
        )

        assertEquals(TransactionSubtitle.Uncategorized(accountName = "Efectivo"), items.single().subtitle)
    }

    @Test
    fun `a categoryId that matches no known category falls back to uncategorized instead of throwing`() {
        val entry = LedgerEntry(
            id = "e5",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p5", "e5", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            categoryId = "cat-deleted",
        )

        val items = service.build(
            entries = listOf(entry),
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = emptyList(),
        )

        assertEquals(TransactionSubtitle.Uncategorized(accountName = "Efectivo"), items.single().subtitle)
    }

    @Test
    fun `entries are ordered newest occurredAt first`() {
        val older = LedgerEntry(
            id = "old",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p-old", "old", "acc-1", "-10")),
            occurredAt = Instant.parse("2026-01-01T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        )
        val newer = LedgerEntry(
            id = "new",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p-new", "new", "acc-1", "-10")),
            occurredAt = Instant.parse("2026-01-10T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-10T00:00:00Z"),
        )

        val items = service.build(
            entries = listOf(older, newer),
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = emptyList(),
        )

        assertEquals(listOf("new", "old"), items.map { it.id })
    }

    @Test
    fun `archived entries are excluded from the list`() {
        val archived = LedgerEntry(
            id = "archived",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p-archived", "archived", "acc-1", "-10")),
            occurredAt = Instant.parse("2026-01-01T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
            archivedAt = Instant.parse("2026-01-02T00:00:00Z"),
        )

        val items = service.build(
            entries = listOf(archived),
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = emptyList(),
        )

        assertTrue(items.isEmpty())
    }

    @Test
    fun `each item carries tag count debt info and reconciliation status unchanged`() {
        val debtInfo = DebtInfo(DebtDirection.OWE, "Carol", DebtStatus.OPEN, null)
        val entry = LedgerEntry(
            id = "e6",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p6", "e6", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            tags = listOf("trip", "shared"),
            debtInfo = debtInfo,
            reconciliationStatus = ReconciliationStatus.RECONCILED,
        )

        val item = service.build(
            entries = listOf(entry),
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = emptyList(),
        ).single()

        assertEquals(2, item.tagCount)
        assertEquals(debtInfo, item.debtInfo)
        assertEquals(ReconciliationStatus.RECONCILED, item.reconciliationStatus)
    }
}
