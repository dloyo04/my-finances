package com.myfinances.reporting.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.FakeAccountRepository
import com.myfinances.reporting.domain.FakeCategoryRepository
import com.myfinances.reporting.domain.FakeLedgerEntryRepository
import com.myfinances.reporting.domain.TransactionSubtitle
import com.myfinances.reporting.domain.TransactionsListService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class GetTransactionsListUseCaseTest {

    private val usd = CurrencyCode("USD")

    private fun account(id: String, name: String) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = usd,
        openingBalance = Money(BigDecimal.ZERO, usd),
        openingDate = LocalDate(2025, 1, 1),
    )

    private fun category(id: String, name: String) = Category(id = id, name = name, kind = CategoryKind.EXPENSE)

    private fun expenseEntry(id: String, accountId: String, amount: String, categoryId: String) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = BigDecimal.parseString(amount), currency = usd),
        ),
        occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        categoryId = categoryId,
    )

    private fun useCase(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        categories: List<Category>,
    ): GetTransactionsListUseCase {
        val accountRepository: AccountRepository = FakeAccountRepository(accounts)
        val ledgerEntryRepository: LedgerEntryRepository = FakeLedgerEntryRepository(entries)
        val categoryRepository = FakeCategoryRepository(categories)
        return GetTransactionsListUseCase(
            accountRepository = accountRepository,
            ledgerEntryRepository = ledgerEntryRepository,
            categoryRepository = categoryRepository,
            transactionsListService = TransactionsListService(),
        )
    }

    @Test
    fun `fetches accounts entries and categories once and delegates to the pure service`() = runTest {
        val useCase = useCase(
            accounts = listOf(account("acc-1", "Efectivo")),
            entries = listOf(expenseEntry("e1", "acc-1", "-50", "cat-1")),
            categories = listOf(category("cat-1", "Groceries")),
        )

        val items = useCase()

        val item = items.single()
        assertEquals("e1", item.id)
        val subtitle = item.subtitle
        assertIs<TransactionSubtitle.Categorized>(subtitle)
        assertEquals("Groceries", subtitle.categoryName)
        assertEquals("Efectivo", subtitle.accountName)
    }

    @Test
    fun `an empty ledger yields an empty list`() = runTest {
        val useCase = useCase(accounts = emptyList(), entries = emptyList(), categories = emptyList())

        val items = useCase()

        assertTrue(items.isEmpty())
    }
}
