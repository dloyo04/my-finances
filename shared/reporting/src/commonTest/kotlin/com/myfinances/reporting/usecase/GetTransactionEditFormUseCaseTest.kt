package com.myfinances.reporting.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.FakeAccountRepository
import com.myfinances.reporting.domain.FakeCategoryRepository
import com.myfinances.reporting.domain.FakeLedgerEntryRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class GetTransactionEditFormUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun account(id: String, name: String, archivedAt: Instant? = null) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = usd,
        openingBalance = Money(BigDecimal.ZERO, usd),
        openingDate = LocalDate(2025, 1, 1),
        archivedAt = archivedAt,
    )

    private fun category(id: String, name: String, archivedAt: Instant? = null) = Category(
        id = id,
        name = name,
        kind = CategoryKind.EXPENSE,
        archivedAt = archivedAt,
    )

    private fun expenseEntry(
        id: String,
        accountId: String,
        categoryId: String?,
    ) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        categoryId = categoryId,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = BigDecimal.parseString("-20"), currency = usd),
        ),
        occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        payee = "Corner store",
        note = "Groceries",
    )

    private fun useCase(
        accounts: List<Account>,
        categories: List<Category>,
        entries: List<LedgerEntry>,
    ) = GetTransactionEditFormUseCase(
        ledgerEntryRepository = FakeLedgerEntryRepository(entries),
        accountRepository = FakeAccountRepository(accounts),
        categoryRepository = FakeCategoryRepository(categories),
    )

    @Test
    fun `an unknown entry id returns null`() = runTest {
        val useCase = useCase(accounts = emptyList(), categories = emptyList(), entries = emptyList())

        val form = useCase("does-not-exist")

        assertNull(form)
    }

    @Test
    fun `returns the raw entry unmodified for a known id`() = runTest {
        val entry = expenseEntry("e1", "acc-1", "cat-1")
        val useCase = useCase(
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = listOf(category("cat-1", "Comida")),
            entries = listOf(entry),
        )

        val form = useCase("e1")

        assertNotNull(form)
        assertEquals(entry, form.entry)
    }

    @Test
    fun `an archived but currently selected category is included in the categories list`() = runTest {
        val archivedAt = Instant.parse("2026-01-06T00:00:00Z")
        val entry = expenseEntry("e1", "acc-1", "cat-old")
        val useCase = useCase(
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = listOf(category("cat-old", "Descontinuada", archivedAt = archivedAt)),
            entries = listOf(entry),
        )

        val form = useCase("e1")

        assertNotNull(form)
        val option = form.categories.find { it.id == "cat-old" }
        assertNotNull(option)
        assertTrue(option.isArchived)
    }

    @Test
    fun `an archived but currently selected account is included in the accounts list`() = runTest {
        val archivedAt = Instant.parse("2026-01-06T00:00:00Z")
        val entry = expenseEntry("e1", "acc-old", "cat-1")
        val useCase = useCase(
            accounts = listOf(account("acc-old", "Cerrada", archivedAt = archivedAt)),
            categories = listOf(category("cat-1", "Comida")),
            entries = listOf(entry),
        )

        val form = useCase("e1")

        assertNotNull(form)
        val option = form.accounts.find { it.id == "acc-old" }
        assertNotNull(option)
        assertTrue(option.isArchived)
    }

    @Test
    fun `the accounts list excludes an archived account that is not on the entry`() = runTest {
        val entry = expenseEntry("e1", "acc-1", "cat-1")
        val useCase = useCase(
            accounts = listOf(
                account("acc-1", "Efectivo"),
                account("acc-2", "Otra cuenta cerrada", archivedAt = Instant.parse("2026-01-06T00:00:00Z")),
            ),
            categories = listOf(category("cat-1", "Comida")),
            entries = listOf(entry),
        )

        val form = useCase("e1")

        assertNotNull(form)
        assertNull(form.accounts.find { it.id == "acc-2" })
    }

    @Test
    fun `the categories list excludes an archived category that is not on the entry`() = runTest {
        val entry = expenseEntry("e1", "acc-1", "cat-1")
        val useCase = useCase(
            accounts = listOf(account("acc-1", "Efectivo")),
            categories = listOf(
                category("cat-1", "Comida"),
                category("cat-2", "Otra descontinuada", archivedAt = Instant.parse("2026-01-06T00:00:00Z")),
            ),
            entries = listOf(entry),
        )

        val form = useCase("e1")

        assertNotNull(form)
        assertNull(form.categories.find { it.id == "cat-2" })
    }
}
