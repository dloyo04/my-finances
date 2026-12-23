package com.nomoney.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.goals.domain.FakeAccountRepository
import com.nomoney.goals.domain.FakeGoalContributionRepository
import com.nomoney.goals.domain.FakeLedgerEntryRepository
import com.nomoney.goals.domain.FakeSavingsGoalRepository
import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.domain.GoalState
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlin.time.Clock
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GetGoalsUseCaseTest {

    private val usd = CurrencyCode("USD")
    private val today = LocalDate(2026, 8, 13)

    private fun useCase(
        goals: List<SavingsGoal> = emptyList(),
        contributions: List<GoalContribution> = emptyList(),
        accounts: List<Account> = emptyList(),
    ) = GetGoalsUseCase(
        savingsGoalRepository = FakeSavingsGoalRepository(goals),
        goalContributionRepository = FakeGoalContributionRepository(contributions),
        accountRepository = FakeAccountRepository(accounts),
        ledgerEntryRepository = FakeLedgerEntryRepository(),
    )

    @Test
    fun `linked goal uses the full live account balance`() = runTest {
        val usdt = CurrencyCode("USDT")
        val account = Account(
            id = "binance", name = "Binance", accountType = AccountType.BANK,
            currency = usdt, openingBalance = Money(BigDecimal.parseString("386"), usdt),
            openingDate = LocalDate(2026, 1, 1),
        )
        val goal = SavingsGoal(
            id = "linked", name = "Goal", targetAmount = Money(BigDecimal.parseString("520"), usdt),
            currentAmount = Money.zero(usdt), accountId = account.id,
        )
        val item = useCase(goals = listOf(goal), accounts = listOf(account)).invoke(today).single()
        assertEquals(0, assertNotNull(item.currentAmount).amount.compareTo(BigDecimal.parseString("386")))
        assertEquals(GoalState.Active, item.state)
    }

    @Test
    fun `mixed contribution currencies do not hide healthy goals`() = runTest {
        val ves = CurrencyCode("VES")
        val mixed = SavingsGoal(id = "mixed", name = "Mixed", targetAmount = Money(BigDecimal.parseString("520"), usd), currentAmount = Money.zero(usd))
        val healthy = SavingsGoal(id = "healthy", name = "Healthy", targetAmount = Money(BigDecimal.parseString("100"), ves), currentAmount = Money.zero(ves))
        val contributions = listOf(
            GoalContribution(id = "c1", goalId = "mixed", delta = Money(BigDecimal.parseString("386"), ves), createdAt = Clock.System.now()),
            GoalContribution(id = "c2", goalId = "healthy", delta = Money(BigDecimal.parseString("10"), ves), createdAt = Clock.System.now()),
            GoalContribution(id = "c3", goalId = "mixed", delta = Money(BigDecimal.parseString("12"), usd), createdAt = Clock.System.now()),
        )
        val result = useCase(goals = listOf(mixed, healthy), contributions = contributions).invoke(today)
        assertEquals(2, result.size)
        assertNull(result.single { it.goalId == "mixed" }.percentComplete)
        assertNull(result.single { it.goalId == "mixed" }.currentAmount)
        assertEquals(0, assertNotNull(result.single { it.goalId == "healthy" }.currentAmount).amount.compareTo(BigDecimal.parseString("10")))
    }

    @Test
    fun `a linked goal whose account currency differs does not take down the rest of the list`() = runTest {
        val ves = CurrencyCode("VES")
        val driftedAccount = Account(
            id = "acc-drifted",
            name = "Bolivares",
            accountType = AccountType.BANK,
            currency = ves,
            openingBalance = Money.zero(ves),
            openingDate = LocalDate(2026, 1, 1),
        )
        // The goal still targets USD while the account it is linked to holds bolivares,
        // which is what an account's currency being edited after the link would leave behind.
        val drifted = SavingsGoal(
            id = "g-drifted",
            name = "Drifted",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "acc-drifted",
        )
        val healthy = SavingsGoal(
            id = "g-healthy",
            name = "Healthy",
            targetAmount = Money(BigDecimal.parseString("200"), usd),
            currentAmount = Money.zero(usd),
        )

        val result = useCase(goals = listOf(drifted, healthy), accounts = listOf(driftedAccount)).invoke(today)

        assertEquals(2, result.size)
        val driftedItem = result.single { it.goalId == "g-drifted" }
        val healthyItem = result.single { it.goalId == "g-healthy" }
        // The unreadable row reports no percentage rather than a fabricated one, and the
        // readable row beside it is unaffected.
        assertNull(driftedItem.percentComplete)
        assertEquals(GoalState.Active, driftedItem.state)
        assertNotNull(healthyItem.percentComplete)
    }

    @Test
    fun `a goal past its target date and incomplete is overdue`() = runTest {
        val goal = SavingsGoal(
            id = "g1",
            name = "Trip",
            targetAmount = Money(BigDecimal.parseString("1000"), usd),
            currentAmount = Money.zero(usd),
            targetDate = LocalDate(2026, 1, 1),
        )
        val result = useCase(goals = listOf(goal)).invoke(today)

        val item = result.single()
        assertEquals(GoalState.Active, item.state)
        assertTrue(item.isOverdue)
    }

    @Test
    fun `a goal at or above one hundred percent is completed`() = runTest {
        val goal = SavingsGoal(
            id = "g1",
            name = "Emergency fund",
            targetAmount = Money(BigDecimal.parseString("500"), usd),
            currentAmount = Money.zero(usd),
        )
        val contributions = listOf(
            GoalContribution(id = "c1", goalId = "g1", delta = Money(BigDecimal.parseString("500"), usd), createdAt = Clock.System.now()),
        )
        val result = useCase(goals = listOf(goal), contributions = contributions).invoke(today)

        assertEquals(GoalState.Completed, result.single().state)
    }

    @Test
    fun `an archived goal never appears as active or completed`() = runTest {
        val goal = SavingsGoal(
            id = "g1",
            name = "Old goal",
            targetAmount = Money(BigDecimal.parseString("100"), usd),
            currentAmount = Money.zero(usd),
            archivedAt = LocalDate(2026, 6, 1),
        )
        val result = useCase(goals = listOf(goal)).invoke(today)

        assertEquals(GoalState.Archived, result.single().state)
    }

    @Test
    fun `a completed goal past its target date is not overdue`() = runTest {
        val goal = SavingsGoal(
            id = "g1",
            name = "Trip",
            targetAmount = Money(BigDecimal.parseString("100"), usd),
            currentAmount = Money.zero(usd),
            targetDate = LocalDate(2026, 1, 1),
        )
        val contributions = listOf(
            GoalContribution(id = "c1", goalId = "g1", delta = Money(BigDecimal.parseString("100"), usd), createdAt = Clock.System.now()),
        )
        val result = useCase(goals = listOf(goal), contributions = contributions).invoke(today)

        val item = result.single()
        assertEquals(GoalState.Completed, item.state)
        assertTrue(!item.isOverdue)
    }

    @Test
    fun `a linked goal carries its account name`() = runTest {
        val account = Account(
            id = "acc-1",
            name = "Savings",
            accountType = AccountType.BANK,
            currency = usd,
            openingBalance = Money(BigDecimal.parseString("100"), usd),
            openingDate = LocalDate(2026, 1, 1),
        )
        val goal = SavingsGoal(
            id = "g1",
            name = "Car",
            targetAmount = Money(BigDecimal.parseString("5000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "acc-1",
        )
        val result = useCase(goals = listOf(goal), accounts = listOf(account)).invoke(today)

        assertEquals("Savings", result.single().linkedAccountName)
    }

    @Test
    fun `a manual goal has no linked account name`() = runTest {
        val goal = SavingsGoal(
            id = "g1",
            name = "Trip",
            targetAmount = Money(BigDecimal.parseString("500"), usd),
            currentAmount = Money.zero(usd),
        )
        val result = useCase(goals = listOf(goal)).invoke(today)

        assertNull(result.single().linkedAccountName)
    }
}
