package com.myfinances.budgets.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.budgets.domain.Budget
import com.myfinances.budgets.domain.FakeAccountRepository
import com.myfinances.budgets.domain.FakeBudgetRepository
import com.myfinances.budgets.domain.FakeCategoryRepository
import com.myfinances.budgets.domain.FakeLedgerEntryRepository
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.CategoryAllocation
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.ledger.domain.Posting
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.ProfitAndLossService
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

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
    fun `TXN-S15 a split entry's spend is attributed per-allocation, not the full posting`() = runTest {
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
