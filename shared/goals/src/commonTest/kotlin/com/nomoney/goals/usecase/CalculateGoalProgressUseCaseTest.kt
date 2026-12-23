package com.nomoney.goals.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.goals.domain.FakeAccountRepository
import com.nomoney.goals.domain.FakeGoalContributionRepository
import com.nomoney.goals.domain.FakeLedgerEntryRepository
import com.nomoney.goals.domain.FakeSavingsGoalRepository
import com.nomoney.goals.domain.GoalContribution
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.first
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class CalculateGoalProgressUseCaseTest {

    private val usd = CurrencyCode("USD")

    @Test
    fun `manual goal current amount is the sum of its contributions`() = runTest {
        val goal = SavingsGoal(id = "g1", name = "Emergency fund", targetAmount = Money(BigDecimal.parseString("1000"), usd), currentAmount = Money.zero(usd))
        val goalRepository = FakeSavingsGoalRepository(listOf(goal))
        val contributionRepository = FakeGoalContributionRepository(
            listOf(
                GoalContribution(id = "c1", goalId = "g1", delta = Money(BigDecimal.parseString("100"), usd), createdAt = Clock.System.now()),
                GoalContribution(id = "c2", goalId = "g1", delta = Money(BigDecimal.parseString("50"), usd), createdAt = Clock.System.now()),
            ),
        )
        val useCase = CalculateGoalProgressUseCase(goalRepository, contributionRepository, FakeAccountRepository(), FakeLedgerEntryRepository())

        val result = useCase("g1")

        assertIs<CalculateGoalProgressUseCase.Result.Calculated>(result)
        assertEquals(Money(BigDecimal.parseString("150"), usd), result.progress.currentAmount)
    }

    @Test
    fun `mixed contribution currencies report unavailable progress without changing history`() = runTest {
        val goal = SavingsGoal(id = "g1", name = "Goal", targetAmount = Money(BigDecimal.parseString("520"), usd), currentAmount = Money.zero(usd))
        val history = listOf(
            GoalContribution(id = "c1", goalId = "g1", delta = Money(BigDecimal.parseString("10"), usd), createdAt = Clock.System.now()),
            GoalContribution(id = "c2", goalId = "g1", delta = Money(BigDecimal.parseString("386"), CurrencyCode("VES")), createdAt = Clock.System.now()),
        )
        val repository = FakeGoalContributionRepository(history)
        val useCase = CalculateGoalProgressUseCase(FakeSavingsGoalRepository(listOf(goal)), repository, FakeAccountRepository(), FakeLedgerEntryRepository())
        assertEquals(CalculateGoalProgressUseCase.Result.ContributionCurrencyMismatch, useCase("g1"))
        assertEquals(history, repository.getForGoal("g1").first())
    }

    @Test
    fun `linked goal current amount is derived live from the account balance`() = runTest {
        val goal = SavingsGoal(
            id = "g2",
            name = "Car",
            targetAmount = Money(BigDecimal.parseString("5000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "acc-1",
        )
        val goalRepository = FakeSavingsGoalRepository(listOf(goal))
        val account = Account(
            id = "acc-1",
            name = "Savings",
            accountType = AccountType.BANK,
            currency = usd,
            openingBalance = Money(BigDecimal.parseString("1000"), usd),
            openingDate = LocalDate(2026, 1, 1),
        )
        val accountRepository = FakeAccountRepository(listOf(account))
        val entry = LedgerEntry(
            id = "e1",
            entryType = EntryType.INCOME,
            postings = listOf(Posting(id = "p1", ledgerEntryId = "e1", accountId = "acc-1", amount = BigDecimal.parseString("200"), currency = usd)),
            occurredAt = Instant.parse("2026-01-05T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-05T00:00:00Z"),
        )
        val ledgerEntryRepository = FakeLedgerEntryRepository(listOf(entry))
        val useCase = CalculateGoalProgressUseCase(goalRepository, FakeGoalContributionRepository(), accountRepository, ledgerEntryRepository)

        val result = useCase("g2")

        assertIs<CalculateGoalProgressUseCase.Result.Calculated>(result)
        assertEquals(Money(BigDecimal.parseString("1200"), usd), result.progress.currentAmount)
    }

    @Test
    fun `returns LinkedAccountNotFound when the linked account no longer exists`() = runTest {
        val goal = SavingsGoal(
            id = "g2",
            name = "Car",
            targetAmount = Money(BigDecimal.parseString("5000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "missing-account",
        )
        val goalRepository = FakeSavingsGoalRepository(listOf(goal))
        val useCase = CalculateGoalProgressUseCase(goalRepository, FakeGoalContributionRepository(), FakeAccountRepository(), FakeLedgerEntryRepository())

        val result = useCase("g2")

        assertEquals(CalculateGoalProgressUseCase.Result.LinkedAccountNotFound, result)
    }

    @Test
    fun `returns GoalNotFound for an unknown id`() = runTest {
        val useCase = CalculateGoalProgressUseCase(FakeSavingsGoalRepository(), FakeGoalContributionRepository(), FakeAccountRepository(), FakeLedgerEntryRepository())

        val result = useCase("missing")

        assertEquals(CalculateGoalProgressUseCase.Result.GoalNotFound, result)
    }

    @Test
    fun `returns LinkedAccountCurrencyMismatch when the linked account currency differs from the target`() = runTest {
        val eur = CurrencyCode("EUR")
        val goal = SavingsGoal(
            id = "g3",
            name = "Car",
            targetAmount = Money(BigDecimal.parseString("5000"), usd),
            currentAmount = Money.zero(usd),
            accountId = "acc-1",
        )
        val goalRepository = FakeSavingsGoalRepository(listOf(goal))
        val account = Account(
            id = "acc-1",
            name = "Savings",
            accountType = AccountType.BANK,
            currency = eur,
            openingBalance = Money(BigDecimal.parseString("1000"), eur),
            openingDate = LocalDate(2026, 1, 1),
        )
        val accountRepository = FakeAccountRepository(listOf(account))
        val useCase = CalculateGoalProgressUseCase(goalRepository, FakeGoalContributionRepository(), accountRepository, FakeLedgerEntryRepository())

        val result = useCase("g3")

        assertEquals(CalculateGoalProgressUseCase.Result.LinkedAccountCurrencyMismatch, result)
    }
}
