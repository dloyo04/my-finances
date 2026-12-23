package com.nomoney.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.goals.domain.FakeAccountRepository
import com.nomoney.goals.domain.FakeSavingsGoalRepository
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class EditSavingsGoalUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val eur = CurrencyCode("EUR")

    private fun existingGoal() = SavingsGoal(
        id = "g1",
        name = "Emergency fund",
        targetAmount = Money(BigDecimal.parseString("1000"), usd),
        currentAmount = Money.zero(usd),
    )

    private fun linkedGoal(accountId: String = "acc-1") = SavingsGoal(
        id = "g1",
        name = "Car fund",
        targetAmount = Money(BigDecimal.parseString("1000"), usd),
        currentAmount = Money.zero(usd),
        accountId = accountId,
    )

    private fun account(id: String, currency: CurrencyCode) = Account(
        id = id,
        name = id,
        accountType = AccountType.BANK,
        currency = currency,
        openingBalance = Money.zero(currency),
        openingDate = LocalDate(2026, 1, 1),
    )

    @Test
    fun `updates name and target of an existing goal`() = runTest {
        val repository = FakeSavingsGoalRepository(listOf(existingGoal()))
        val useCase = EditSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            goalId = "g1",
            name = "Vacation fund",
            targetAmount = Money(BigDecimal.parseString("2000"), usd),
            targetDate = null,
            accountId = null,
        )

        assertEquals(EditSavingsGoalUseCase.Result.Updated, result)
        assertEquals("Vacation fund", repository.getById("g1")?.name)
    }

    @Test
    fun `returns GoalNotFound for an unknown id`() = runTest {
        val repository = FakeSavingsGoalRepository()
        val useCase = EditSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            goalId = "missing",
            name = "Vacation fund",
            targetAmount = Money(BigDecimal.parseString("2000"), usd),
            targetDate = null,
            accountId = null,
        )

        assertEquals(EditSavingsGoalUseCase.Result.GoalNotFound, result)
    }

    @Test
    fun `rejects a blank name`() = runTest {
        val repository = FakeSavingsGoalRepository(listOf(existingGoal()))
        val useCase = EditSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(goalId = "g1", name = "", targetAmount = Money(BigDecimal.parseString("2000"), usd), targetDate = null, accountId = null)

        assertEquals(EditSavingsGoalUseCase.Result.BlankName, result)
    }

    @Test
    fun `rejects changing the currency of an existing manual goal`() = runTest {
        val repository = FakeSavingsGoalRepository(listOf(existingGoal()))
        val result = EditSavingsGoalUseCase(repository, FakeAccountRepository())(
            goalId = "g1", name = "Changed", targetAmount = Money(BigDecimal.parseString("2000"), eur),
            targetDate = null, accountId = null,
        )
        assertEquals(EditSavingsGoalUseCase.Result.CurrencyChangeNotAllowed, result)
        assertEquals(existingGoal(), repository.getById("g1"))
    }

    @Test
    fun `rejects editing a goal into a currency mismatch`() = runTest {
        val repository = FakeSavingsGoalRepository(listOf(linkedGoal()))
        val accountRepository = FakeAccountRepository(listOf(account("acc-1", usd)))
        val useCase = EditSavingsGoalUseCase(repository, accountRepository)

        val result = useCase(
            goalId = "g1",
            name = "Car fund",
            targetAmount = Money(BigDecimal.parseString("2000"), eur),
            targetDate = null,
            accountId = "acc-1",
        )

        assertEquals(EditSavingsGoalUseCase.Result.LinkedAccountCurrencyMismatch, result)
        assertEquals(usd, repository.getById("g1")?.targetAmount?.currency)
    }

    @Test
    fun `rejects editing a goal to link an unknown account`() = runTest {
        val repository = FakeSavingsGoalRepository(listOf(existingGoal()))
        val useCase = EditSavingsGoalUseCase(repository, FakeAccountRepository())

        val result = useCase(
            goalId = "g1",
            name = "Emergency fund",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            targetDate = null,
            accountId = "missing-account",
        )

        assertEquals(EditSavingsGoalUseCase.Result.LinkedAccountNotFound, result)
    }
}
