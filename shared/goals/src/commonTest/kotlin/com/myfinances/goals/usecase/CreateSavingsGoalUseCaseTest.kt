package com.myfinances.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.goals.domain.FakeAccountRepository
import com.myfinances.goals.domain.FakeSavingsGoalRepository
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CreateSavingsGoalUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")

    private fun account(id: String, currency: CurrencyCode) = Account(
        id = id,
        name = id,
        accountType = AccountType.BANK,
        currency = currency,
        openingBalance = Money.zero(currency),
        openingDate = LocalDate(2026, 1, 1),
    )

    @Test
    fun `creates a goal with a valid name and target`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            id = "g1",
            name = "Emergency fund",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            currentAmount = Money.zero(usd),
        )

        assertIs<CreateSavingsGoalUseCase.Result.Created>(result)
        assertEquals("Emergency fund", result.goal.name)
    }

    @Test
    fun `rejects a blank name`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            id = "g1",
            name = "   ",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            currentAmount = Money.zero(usd),
        )

        assertEquals(CreateSavingsGoalUseCase.Result.BlankName, result)
    }

    @Test
    fun `rejects a non-positive target amount`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            id = "g1",
            name = "Emergency fund",
            targetAmount = Money.zero(usd),
            currentAmount = Money.zero(usd),
        )

        assertEquals(CreateSavingsGoalUseCase.Result.InvalidTargetAmount, result)
    }

    @Test
    fun `creates a linked goal when its currency matches the account`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val accountRepository = FakeAccountRepository(listOf(account("acc-1", usd)))
        val useCase = CreateSavingsGoalUseCase(repository, accountRepository)

        val result = useCase(
            id = "g1",
            name = "Car",
            targetAmount = Money(BigDecimal.parseString("5000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "acc-1",
        )

        assertIs<CreateSavingsGoalUseCase.Result.Created>(result)
    }

    @Test
    fun `rejects a linked goal whose target currency differs from the account`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val accountRepository = FakeAccountRepository(listOf(account("acc-1", eur)))
        val useCase = CreateSavingsGoalUseCase(repository, accountRepository)

        val result = useCase(
            id = "g1",
            name = "Car",
            targetAmount = Money(BigDecimal.parseString("5000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "acc-1",
        )

        assertEquals(CreateSavingsGoalUseCase.Result.LinkedAccountCurrencyMismatch, result)
    }

    @Test
    fun `rejects a linked goal targeting an unknown account`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            id = "g1",
            name = "Car",
            targetAmount = Money(BigDecimal.parseString("5000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "missing-account",
        )

        assertEquals(CreateSavingsGoalUseCase.Result.LinkedAccountNotFound, result)
    }

    @Test
    fun `a manual goal is unaffected by the currency guard`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = CreateSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            id = "g1",
            name = "Trip",
            targetAmount = Money(BigDecimal.parseString("500"), usd),
            currentAmount = Money.zero(usd),
            accountId = null,
        )

        assertIs<CreateSavingsGoalUseCase.Result.Created>(result)
    }
}
