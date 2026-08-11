package com.myfinances.reporting.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.domain.ReconciliationStatus
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

class TransactionDetailServiceTest {

    private val usd = CurrencyCode("USD")
    private val service = TransactionDetailService()

    private fun account(
        id: String,
        name: String,
        archivedAt: Instant? = null,
    ) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = usd,
        openingBalance = Money(BigDecimal.ZERO, usd),
        openingDate = kotlinx.datetime.LocalDate(2025, 1, 1),
        archivedAt = archivedAt,
    )

    private fun category(
        id: String,
        name: String,
        archivedAt: Instant? = null,
    ) = Category(id = id, name = name, kind = CategoryKind.EXPENSE, archivedAt = archivedAt)

    private fun posting(id: String, entryId: String, accountId: String, amount: String) = Posting(
        id = id,
        ledgerEntryId = entryId,
        accountId = accountId,
        amount = BigDecimal.parseString(amount),
        currency = usd,
    )

    @Test
    fun `transfer entry maps both legs by sign not row order`() {
        val entry = LedgerEntry(
            id = "e1",
            entryType = EntryType.TRANSFER,
            postings = listOf(
                // credit leg listed FIRST to prove the mapping follows sign, not order
                posting("p2", "e1", "acc-to", "100"),
                posting("p1", "e1", "acc-from", "-100"),
            ),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf(
                "acc-from" to account("acc-from", "Efectivo"),
                "acc-to" to account("acc-to", "Banco"),
            ),
            categoriesById = emptyMap(),
        )

        val accounts = detail.accounts
        assertIs<TransactionAccounts.Transfer>(accounts)
        assertEquals("Efectivo", accounts.fromName)
        assertEquals("Banco", accounts.toName)
        assertEquals(0, accounts.movedAmount.amount.compareTo(BigDecimal.parseString("100")))
    }

    @Test
    fun `split entry yields one line per allocation with full breakdown`() {
        val entry = LedgerEntry(
            id = "e2",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p2", "e2", "acc-1", "-80")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            categoryAllocations = listOf(
                CategoryAllocation(categoryId = "cat-1", amount = Money(BigDecimal.parseString("30"), usd)),
                CategoryAllocation(categoryId = "cat-2", amount = Money(BigDecimal.parseString("50"), usd)),
            ),
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf("acc-1" to account("acc-1", "Banco")),
            categoriesById = mapOf(
                "cat-1" to category("cat-1", "Groceries"),
                "cat-2" to category("cat-2", "Transport"),
            ),
        )

        val categorization = detail.categorization
        assertIs<TransactionCategorization.Split>(categorization)
        assertEquals(2, categorization.lines.size)
        assertEquals("Groceries", categorization.lines[0].categoryName)
        assertEquals(0, categorization.lines[0].amount.amount.compareTo(BigDecimal.parseString("30")))
        assertEquals("Transport", categorization.lines[1].categoryName)
        assertEquals(0, categorization.lines[1].amount.amount.compareTo(BigDecimal.parseString("50")))
    }

    @Test
    fun `archived category resolves with its stored name and an archived flag never blank or throwing`() {
        val entry = LedgerEntry(
            id = "e3",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p3", "e3", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            categoryId = "cat-1",
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf("acc-1" to account("acc-1", "Efectivo")),
            categoriesById = mapOf(
                "cat-1" to category("cat-1", "Groceries", archivedAt = Instant.parse("2026-01-02T00:00:00Z")),
            ),
        )

        val categorization = detail.categorization
        assertIs<TransactionCategorization.Categorized>(categorization)
        assertEquals("Groceries", categorization.name)
        assertEquals(true, categorization.isArchived)
    }

    @Test
    fun `archived account resolves with its stored name and an archived flag never blank or throwing`() {
        val entry = LedgerEntry(
            id = "e4",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p4", "e4", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf(
                "acc-1" to account("acc-1", "Efectivo", archivedAt = Instant.parse("2026-01-02T00:00:00Z")),
            ),
            categoriesById = emptyMap(),
        )

        val accounts = detail.accounts
        assertIs<TransactionAccounts.Single>(accounts)
        assertEquals("Efectivo", accounts.name)
        assertEquals(true, accounts.isArchived)
    }

    @Test
    fun `debt-marked entry carries direction counterparty and status through unchanged`() {
        val debtInfo = DebtInfo(DebtDirection.OWE, "Carol", DebtStatus.OPEN, null)
        val entry = LedgerEntry(
            id = "e5",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p5", "e5", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            debtInfo = debtInfo,
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf("acc-1" to account("acc-1", "Efectivo")),
            categoriesById = emptyMap(),
        )

        assertEquals(debtInfo, detail.debtInfo)
    }

    @Test
    fun `tags and reconciliation status are included as structured fields`() {
        val entry = LedgerEntry(
            id = "e6",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p6", "e6", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            tags = listOf("trip", "shared"),
            reconciliationStatus = ReconciliationStatus.RECONCILED,
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf("acc-1" to account("acc-1", "Efectivo")),
            categoriesById = emptyMap(),
        )

        assertEquals(listOf("trip", "shared"), detail.tags)
        assertEquals(ReconciliationStatus.RECONCILED, detail.reconciliationStatus)
    }

    @Test
    fun `empty optional fields map to null or absent never blank`() {
        val entry = LedgerEntry(
            id = "e7",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p7", "e7", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf("acc-1" to account("acc-1", "Efectivo")),
            categoriesById = emptyMap(),
        )

        assertNull(detail.payee)
        assertNull(detail.note)
        assertEquals(TransactionCategorization.Uncategorized, detail.categorization)
        assertEquals(emptyList(), detail.tags)
    }

    @Test
    fun `archived entry keeps its archivedAt timestamp copied through unfiltered`() {
        val entry = LedgerEntry(
            id = "e8",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p8", "e8", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-01T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
            archivedAt = Instant.parse("2026-01-02T00:00:00Z"),
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf("acc-1" to account("acc-1", "Efectivo")),
            categoriesById = emptyMap(),
        )

        assertEquals(Instant.parse("2026-01-02T00:00:00Z"), detail.archivedAt)
    }

    @Test
    fun `an unresolvable category id falls back to uncategorized instead of throwing`() {
        val entry = LedgerEntry(
            id = "e9",
            entryType = EntryType.EXPENSE,
            postings = listOf(posting("p9", "e9", "acc-1", "-20")),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
            categoryId = "cat-deleted",
        )

        val detail = service.build(
            entry = entry,
            accountsById = mapOf("acc-1" to account("acc-1", "Efectivo")),
            categoriesById = emptyMap(),
        )

        assertEquals(TransactionCategorization.Uncategorized, detail.categorization)
    }
}
