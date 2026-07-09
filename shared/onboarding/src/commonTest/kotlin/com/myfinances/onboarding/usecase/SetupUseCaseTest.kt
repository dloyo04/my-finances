package com.myfinances.onboarding.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.CategoryTreeSeeder
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.usecase.CreateAccountUseCase
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.onboarding.domain.FirstAccountInput
import com.myfinances.onboarding.domain.SetupInput
import com.myfinances.onboarding.domain.SetupResult
import com.myfinances.sources.usecase.CreateIncomeSourceUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
