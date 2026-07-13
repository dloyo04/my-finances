package com.myfinances.onboarding.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.onboarding.domain.FirstAccountInput
import com.myfinances.onboarding.domain.FirstIncomeSourceInput
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests for [SetupUseCase], extended incrementally as its steps are implemented — one
 * growing suite rather than a new file per step.
 */
class SetupUseCaseTest {

    private val account = FirstAccountInput(
        id = "account-1",
        name = "Checking",
        accountType = AccountType.BANK,
        currency = CurrencyCode("USD"),
        openingBalance = Money(BigDecimal.ZERO, CurrencyCode("USD")),
        openingDate = LocalDate(2026, 1, 1),
    )

    private fun buildUseCase(
        categoryRepository: FakeCategoryRepository = FakeCategoryRepository(),
        accountRepository: FakeAccountRepository = FakeAccountRepository(),
        incomeSourceRepository: FakeIncomeSourceRepository = FakeIncomeSourceRepository(),
        onboardingStateRepository: FakeOnboardingStateRepository = FakeOnboardingStateRepository(),
    ): SetupUseCase = SetupUseCase(
        categoryTreeSeeder = CategoryTreeSeeder(categoryRepository),
        createAccountUseCase = CreateAccountUseCase(accountRepository),
        accountRepository = accountRepository,
        createIncomeSourceUseCase = CreateIncomeSourceUseCase(incomeSourceRepository),
        incomeSourceRepository = incomeSourceRepository,
        onboardingStateRepository = onboardingStateRepository,
    )

    @Test
    fun `invoke seeds default categories when none exist yet`() = runTest {
        val categoryRepository = FakeCategoryRepository()
        val useCase = buildUseCase(categoryRepository = categoryRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(1, categoryRepository.createAllCallCount)
    }

    @Test
    fun `invoke does not reseed categories when they already exist`() = runTest {
        val categoryRepository = FakeCategoryRepository(
            initialCategories = listOf(
                com.myfinances.categorization.domain.Category(
                    id = "cat-1",
                    name = "Existing",
                    kind = com.myfinances.categorization.domain.CategoryKind.EXPENSE,
                ),
            ),
        )
        val useCase = buildUseCase(categoryRepository = categoryRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(0, categoryRepository.createAllCallCount)
    }

    @Test
    fun `invoke creates the first account when it does not exist yet`() = runTest {
        val accountRepository = FakeAccountRepository()
        val useCase = buildUseCase(accountRepository = accountRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(1, accountRepository.createCallCount)
        assertTrue(accountRepository.getById(account.id) != null)
    }

    @Test
    fun `invoke does not recreate the account on a re-run with the same id`() = runTest {
        val accountRepository = FakeAccountRepository(
            initialAccounts = listOf(
                com.myfinances.ledger.domain.Account(
                    id = account.id,
                    name = account.name,
                    accountType = account.accountType,
                    currency = account.currency,
                    openingBalance = account.openingBalance,
                    openingDate = account.openingDate,
                ),
            ),
        )
        val useCase = buildUseCase(accountRepository = accountRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(0, accountRepository.createCallCount)
        assertEquals(SetupResult.Success, result)
    }

    @Test
    fun `invoke persists the base currency when it is valid`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository()
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("EUR")))

        assertEquals(SetupResult.Success, result)
        assertEquals(CurrencyCode("EUR"), onboardingStateRepository.getBaseCurrency())
    }

    @Test
    fun `invoke overwrites a previously persisted base currency on re-run`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository(
            initialBaseCurrency = CurrencyCode("USD"),
        )
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        useCase(SetupInput(account = account, baseCurrency = CurrencyCode("EUR")))

        assertEquals(CurrencyCode("EUR"), onboardingStateRepository.getBaseCurrency())
    }

    @Test
    fun `invoke fails at BASE_CURRENCY step when the currency is unsupported and persists nothing`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository()
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("XXX")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY), result)
        assertNull(onboardingStateRepository.getBaseCurrency())
        assertFalse(onboardingStateRepository.isSetupComplete())
    }

    @Test
    fun `invoke creates the optional income source when it does not exist yet`() = runTest {
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
        val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")

        val result = useCase(
            SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
        )

        assertEquals(SetupResult.Success, result)
        assertEquals(1, incomeSourceRepository.createCallCount)
        assertTrue(incomeSourceRepository.getById(incomeSource.id) != null)
    }

    @Test
    fun `invoke does not create an income source when none is provided`() = runTest {
        val incomeSourceRepository = FakeIncomeSourceRepository()
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.Success, result)
        assertEquals(0, incomeSourceRepository.createCallCount)
    }

    @Test
    fun `invoke does not recreate the income source on a re-run with the same id`() = runTest {
        val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")
        val incomeSourceRepository = FakeIncomeSourceRepository(
            initialSources = listOf(
                com.myfinances.sources.domain.IncomeSource(
                    id = incomeSource.id,
                    name = incomeSource.name,
                ),
            ),
        )
        val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)

        val result = useCase(
            SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
        )

        assertEquals(0, incomeSourceRepository.createCallCount)
        assertEquals(1, incomeSourceRepository.getAll().first().size)
        assertEquals(SetupResult.Success, result)
    }

    @Test
    fun `invoke marks first-run complete only after every prior step succeeds`() = runTest {
        val onboardingStateRepository = FakeOnboardingStateRepository()
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.Success, result)
        assertTrue(onboardingStateRepository.isSetupComplete())
    }

    @Test
    fun `invoke resumes an interrupted run without duplicating prior steps and marks complete exactly once`() =
        runTest {
            val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")
            val categoryRepository = FakeCategoryRepository(
                initialCategories = listOf(
                    com.myfinances.categorization.domain.Category(
                        id = "cat-1",
                        name = "Existing",
                        kind = com.myfinances.categorization.domain.CategoryKind.EXPENSE,
                    ),
                ),
            )
            val accountRepository = FakeAccountRepository(
                initialAccounts = listOf(
                    com.myfinances.ledger.domain.Account(
                        id = account.id,
                        name = account.name,
                        accountType = account.accountType,
                        currency = account.currency,
                        openingBalance = account.openingBalance,
                        openingDate = account.openingDate,
                    ),
                ),
            )
            val onboardingStateRepository = FakeOnboardingStateRepository(
                initialBaseCurrency = CurrencyCode("USD"),
                initialSetupComplete = false,
            )
            val incomeSourceRepository = FakeIncomeSourceRepository()
            val useCase = buildUseCase(
                categoryRepository = categoryRepository,
                accountRepository = accountRepository,
                incomeSourceRepository = incomeSourceRepository,
                onboardingStateRepository = onboardingStateRepository,
            )

            val result = useCase(
                SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
            )

            assertEquals(SetupResult.Success, result)
            assertEquals(0, categoryRepository.createAllCallCount)
            assertEquals(0, accountRepository.createCallCount)
            assertEquals(1, incomeSourceRepository.createCallCount)
            assertTrue(onboardingStateRepository.isSetupComplete())
        }

    @Test
    fun `invoke fails at CATEGORY_SEED step and carries the thrown cause when seeding throws`() = runTest {
        val failure = IllegalStateException("category seed boom")
        val categoryRepository = FakeCategoryRepository(throwOnCreateAll = failure)
        val useCase = buildUseCase(categoryRepository = categoryRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.CATEGORY_SEED, failure), result)
    }

    @Test
    fun `invoke fails at ACCOUNT step and carries the thrown cause when account creation throws`() = runTest {
        val failure = IllegalStateException("account create boom")
        val accountRepository = FakeAccountRepository(throwOnCreate = failure)
        val useCase = buildUseCase(accountRepository = accountRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.ACCOUNT, failure), result)
    }

    @Test
    fun `invoke fails at BASE_CURRENCY step and carries the thrown cause when persisting throws`() = runTest {
        val failure = IllegalStateException("persist boom")
        val onboardingStateRepository = FakeOnboardingStateRepository(throwOnPersistBaseCurrency = failure)
        val useCase = buildUseCase(onboardingStateRepository = onboardingStateRepository)

        val result = useCase(SetupInput(account = account, baseCurrency = CurrencyCode("USD")))

        assertEquals(SetupResult.FailedAt(SetupResult.Step.BASE_CURRENCY, failure), result)
    }

    @Test
    fun `invoke fails at INCOME_SOURCE step and carries the thrown cause when income source creation throws`() =
        runTest {
            val failure = IllegalStateException("income source create boom")
            val incomeSourceRepository = FakeIncomeSourceRepository(throwOnCreate = failure)
            val useCase = buildUseCase(incomeSourceRepository = incomeSourceRepository)
            val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")

            val result = useCase(
                SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
            )

            assertEquals(SetupResult.FailedAt(SetupResult.Step.INCOME_SOURCE, failure), result)
        }

    @Test
    fun `invoke re-run after setup already complete remains idempotent across every step`() = runTest {
        val incomeSource = FirstIncomeSourceInput(id = "income-1", name = "Salary")
        val categoryRepository = FakeCategoryRepository(
            initialCategories = listOf(
                com.myfinances.categorization.domain.Category(
                    id = "cat-1",
                    name = "Existing",
                    kind = com.myfinances.categorization.domain.CategoryKind.EXPENSE,
                ),
            ),
        )
        val accountRepository = FakeAccountRepository(
            initialAccounts = listOf(
                com.myfinances.ledger.domain.Account(
                    id = account.id,
                    name = account.name,
                    accountType = account.accountType,
                    currency = account.currency,
                    openingBalance = account.openingBalance,
                    openingDate = account.openingDate,
                ),
            ),
        )
        val incomeSourceRepository = FakeIncomeSourceRepository(
            initialSources = listOf(
                com.myfinances.sources.domain.IncomeSource(
                    id = incomeSource.id,
                    name = incomeSource.name,
                ),
            ),
        )
        val onboardingStateRepository = FakeOnboardingStateRepository(
            initialBaseCurrency = CurrencyCode("USD"),
            initialSetupComplete = true,
        )
        val useCase = buildUseCase(
            categoryRepository = categoryRepository,
            accountRepository = accountRepository,
            incomeSourceRepository = incomeSourceRepository,
            onboardingStateRepository = onboardingStateRepository,
        )

        val result = useCase(
            SetupInput(account = account, baseCurrency = CurrencyCode("USD"), incomeSource = incomeSource),
        )

        assertEquals(SetupResult.Success, result)
        assertEquals(0, categoryRepository.createAllCallCount)
        assertEquals(0, accountRepository.createCallCount)
        assertEquals(0, incomeSourceRepository.createCallCount)
        assertTrue(onboardingStateRepository.isSetupComplete())
    }
}
