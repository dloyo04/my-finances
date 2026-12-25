package com.nomoney.budgets.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.budgets.domain.Budget
import com.nomoney.budgets.domain.FakeAccountRepository
import com.nomoney.budgets.domain.FakeBudgetRepository
import com.nomoney.budgets.domain.FakeCategoryRepository
import com.nomoney.budgets.domain.FakeLedgerEntryRepository
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.CategoryAllocation
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalculateAvailableToBudgetUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")
    private val jan = LocalDate(2026, 1, 1)

    private fun account(
        id: String,
        opening: String,
        currency: CurrencyCode = usd,
        type: AccountType = AccountType.BANK,
    ) = Account(
        id = id,
        name = id,
        accountType = type,
        currency = currency,
        openingBalance = Money(BigDecimal.parseString(opening), currency),
        openingDate = LocalDate(2025, 1, 1),
    )

    private fun splitExpense(id: String, occurredAt: LocalDate) = LedgerEntry(
        id = id,
        entryType = EntryType.EXPENSE,
        postings = listOf(
            Posting(id = "$id-p", ledgerEntryId = id, accountId = "acc-1", amount = BigDecimal.parseString("-100"), currency = usd),
        ),
        occurredAt = Instant.parse("${occurredAt}T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        categoryAllocations = listOf(
            CategoryAllocation("groceries", Money(BigDecimal.parseString("60"), usd)),
            CategoryAllocation("household", Money(BigDecimal.parseString("40"), usd)),
        ),
    )

    @Test
    fun `switching currencies keeps separate rollover and account balances`() = runTest {
        val ves = CurrencyCode("VES")
        val feb = LocalDate(2026, 2, 1)
        val budgets = FakeBudgetRepository(listOf(
            Budget("usd", "groceries", jan, Money(BigDecimal.parseString("100"), usd)),
            Budget("ves", "groceries", feb, Money(BigDecimal.parseString("200"), ves)),
        ))
        val entries = FakeLedgerEntryRepository(listOf(splitExpense("expense", LocalDate(2026, 1, 5))))
        val categories = FakeCategoryRepository(listOf(
            Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE),
            Category(id = "household", name = "Household", kind = CategoryKind.EXPENSE),
        ))
        val accounts = FakeAccountRepository(listOf(account("acc-1", "1000"), account("ves-account", "500", ves)))
        val useCase = CalculateAvailableToBudgetUseCase(budgets, accounts, entries, ProfitAndLossService(entries, categories))

        val before = useCase(feb, usd)
        val switched = useCase(feb, ves)
        val restored = useCase(feb, usd)
        assertEquals(Money(BigDecimal.parseString("40"), usd), before.perCategory.single().rolloverIn)
        assertEquals(Money(BigDecimal.parseString("860"), usd), before.readyToAssign)
        assertEquals(Money(BigDecimal.parseString("200"), ves), switched.perCategory.single().available)
        assertEquals(Money(BigDecimal.parseString("300"), ves), switched.readyToAssign)
        assertEquals(before, restored)
        assertTrue(before.excludesOtherCurrencies && switched.excludesOtherCurrencies)
        assertEquals(usd, budgets.getById("usd")?.limit?.currency)
        assertEquals(ves, budgets.getById("ves")?.limit?.currency)
    }

    @Test
    fun `a split entry spend is attributed per-allocation rather than as the full posting`() = runTest {
        val budget = Budget(id = "b1", categoryId = "groceries", month = jan, limit = Money(BigDecimal.parseString("200"), usd))
        val budgetRepository = FakeBudgetRepository(listOf(budget))
        val categoryRepository = FakeCategoryRepository(
            listOf(
                Category(id = "groceries", name = "Groceries", kind = CategoryKind.EXPENSE),
                Category(id = "household", name = "Household", kind = CategoryKind.EXPENSE),
            ),
        )
        val ledgerEntryRepository = FakeLedgerEntryRepository(listOf(splitExpense("e1", LocalDate(2026, 1, 5))))
        val accountRepository = FakeAccountRepository(listOf(account("acc-1", "1000")))
        val profitAndLossService = ProfitAndLossService(ledgerEntryRepository, categoryRepository)
        val useCase = CalculateAvailableToBudgetUseCase(
            budgetRepository = budgetRepository,
            accountRepository = accountRepository,
            ledgerEntryRepository = ledgerEntryRepository,
            profitAndLossService = profitAndLossService,
        )

        val result = useCase(targetMonth = jan)

        val groceries = result.perCategory.single { it.categoryId == "groceries" }
        assertEquals(Money(BigDecimal.parseString("60"), usd), groceries.spent)
        assertEquals(Money(BigDecimal.parseString("140"), usd), groceries.available)
    }

    @Test
    fun `only liquid non-archived base-currency accounts feed Ready-to-Assign`() = runTest {
        val budgetRepository = FakeBudgetRepository()
        val categoryRepository = FakeCategoryRepository()
        val ledgerEntryRepository = FakeLedgerEntryRepository()
        val accountRepository = FakeAccountRepository(
            listOf(
                account("acc-1", "2000"),
                account("acc-2", "500", currency = eur),
                account("acc-3", "300", type = AccountType.CREDIT_CARD_RESERVED),
            ),
        )
        val profitAndLossService = ProfitAndLossService(ledgerEntryRepository, categoryRepository)
        val useCase = CalculateAvailableToBudgetUseCase(
            budgetRepository = budgetRepository,
            accountRepository = accountRepository,
            ledgerEntryRepository = ledgerEntryRepository,
            profitAndLossService = profitAndLossService,
        )

        val result = useCase(targetMonth = jan)

        assertEquals(Money(BigDecimal.parseString("2000"), usd), result.readyToAssign)
    }
}
