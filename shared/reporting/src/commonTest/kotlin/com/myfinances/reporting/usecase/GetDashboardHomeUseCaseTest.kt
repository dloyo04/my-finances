package com.myfinances.reporting.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.DebtDirection
import com.myfinances.ledger.domain.DebtInfo
import com.myfinances.ledger.domain.DebtStatus
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.ledger.repository.AccountRepository
import com.myfinances.ledger.repository.LedgerEntryRepository
import com.myfinances.money.BaseCurrencyConfig
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.DashboardHomeService
import com.myfinances.reporting.domain.DashboardService
import com.myfinances.reporting.domain.FakeAccountRepository
import com.myfinances.reporting.domain.FakeCategoryRepository
import com.myfinances.reporting.domain.FakeLedgerEntryRepository
import com.myfinances.reporting.domain.ProfitAndLossService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class GetDashboardHomeUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val from = LocalDate(2026, 1, 1)
    private val to = LocalDate(2026, 1, 31)

    private fun account(id: String, name: String, opening: String, currency: CurrencyCode = usd) = Account(
        id = id,
        name = name,
        accountType = AccountType.BANK,
        currency = currency,
        openingBalance = Money(BigDecimal.parseString(opening), currency),
        openingDate = LocalDate(2025, 1, 1),
    )

    private fun category(id: String, name: String) = Category(id = id, name = name, kind = CategoryKind.EXPENSE)

    private fun expenseEntry(id: String, accountId: String, amount: String, categoryId: String, debtInfo: DebtInfo? = null) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = accountId, amount = BigDecimal.parseString(amount), currency = usd),
        ),
        occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        categoryId = categoryId,
        debtInfo = debtInfo,
    )

    private fun useCase(
        accounts: List<Account>,
        entries: List<LedgerEntry>,
        categories: List<Category>,
    ): GetDashboardHomeUseCase {
        val accountRepository: AccountRepository = FakeAccountRepository(accounts)
        val ledgerEntryRepository: LedgerEntryRepository = FakeLedgerEntryRepository(entries)
        val categoryRepository = FakeCategoryRepository(categories)
        return GetDashboardHomeUseCase(
            accountRepository = accountRepository,
            ledgerEntryRepository = ledgerEntryRepository,
            categoryRepository = categoryRepository,
            baseCurrencyConfig = BaseCurrencyConfig(usd),
            dashboardService = DashboardService(accountRepository, ledgerEntryRepository),
            profitAndLossService = ProfitAndLossService(ledgerEntryRepository, categoryRepository),
            dashboardHomeService = DashboardHomeService(),
        )
    }

    @Test
    fun `a debt-tagged entry still reaches the category breakdown`() = runTest {
        val debtEntry = expenseEntry(
            id = "e1",
            accountId = "acc-1",
            amount = "-200",
            categoryId = "cat-1",
            debtInfo = DebtInfo(DebtDirection.OWE, "Carol", DebtStatus.OPEN, null),
        )
        val useCase = useCase(
            accounts = listOf(account("acc-1", "Checking", "0")),
            entries = listOf(debtEntry),
            categories = listOf(category("cat-1", "Groceries")),
        )

        val home = useCase(from, to)

        assertEquals(1, home.categoryShares.size)
        assertEquals(Money(BigDecimal.parseString("200"), usd), home.categoryShares.single().amount)
        assertEquals(Money(BigDecimal.parseString("-200"), usd), home.summary.totalBalance)
    }

    @Test
    fun `a foreign-currency account is excluded from the hero total but present in per-account balances`() = runTest {
        val useCase = useCase(
            accounts = listOf(
                account("acc-1", "Checking", "1000"),
                account("acc-2", "EUR Savings", "500", currency = eur),
            ),
            entries = emptyList(),
            categories = emptyList(),
        )

        val home = useCase(from, to)

        assertEquals(Money(BigDecimal.parseString("1000"), usd), home.summary.totalBalance)
        assertEquals(2, home.summary.accountBalances.size)
        assertTrue(home.summary.accountBalances.any { it.accountId == "acc-2" && it.balance.currency == eur })
    }
}
