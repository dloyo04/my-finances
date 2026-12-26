package com.nomoney.android.feedback

import android.app.Application
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.android.feedback.fixtures.*
import com.nomoney.feature.goals.GoalsViewModel
import com.nomoney.feature.recurring.RecurringViewModel
import com.nomoney.goals.domain.SavingsGoal
import com.nomoney.goals.usecase.*
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.money.BaseCurrencyConfig
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.recurring.domain.RecurringFrequency
import com.nomoney.recurring.domain.RecurringScheduleService
import com.nomoney.recurring.domain.RecurringTemplate
import com.nomoney.recurring.domain.RecurringTemplateStatus
import com.nomoney.recurring.usecase.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MutationFeedbackTest {
    private val usd = CurrencyCode("USD")
    private val now = Instant.parse("2026-01-01T00:00:00Z")

    @Test fun `archive only calls success for an existing goal`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val goals = FakeSavingsGoalRepository(listOf(SavingsGoal("g1", "Meta", Money(BigDecimal.TEN, usd), Money.zero(usd))))
            val contributions = FakeGoalContributionRepository()
            val accounts = FakeAccountRepository()
            val entries = FakeLedgerEntryRepository()
            val vm = GoalsViewModel(
                GetGoalsUseCase(goals, contributions, accounts, entries),
                GetGoalProjectionUseCase(contributions, CalculateGoalProgressUseCase(goals, contributions, accounts, entries)),
                contributions, CreateSavingsGoalUseCase(goals, accounts), EditSavingsGoalUseCase(goals, accounts),
                ArchiveSavingsGoalUseCase(goals), RecordGoalContributionUseCase(goals, contributions), accounts, BaseCurrencyConfig(),
            )
            advanceUntilIdle()
            var successes = 0
            vm.archive("missing") { successes++ }
            advanceUntilIdle()
            assertEquals(0, successes)
            assertEquals("No se encontró la meta", vm.state.value.errorMessage)
            vm.archive("g1") { successes++ }
            assertEquals(0, successes)
            advanceUntilIdle()
            assertEquals(1, successes)
            assertNotNull(goals.getById("g1")?.archivedAt)
        } finally { Dispatchers.resetMain() }
    }

    @Test fun `recurring callbacks follow successful persistence only`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = FakeRecurringTemplateRepository(listOf(RecurringTemplate(
                id = "r1", name = "Servicio", amount = Money(BigDecimal.TEN, usd), sourceId = "acc-1",
                startDate = LocalDate(2026, 1, 1), frequency = RecurringFrequency.MONTHLY, createdAt = now, updatedAt = now,
            )))
            val create = CreateTransactionUseCase(FakeLedgerEntryRepository())
            val vm = RecurringViewModel(repo, FakeAccountRepository(), FakeCategoryRepository(), BaseCurrencyConfig(),
                CreateRecurringTemplateUseCase(repo), EditRecurringTemplateUseCase(repo), PauseRecurringTemplateUseCase(repo),
                ResumeRecurringTemplateUseCase(repo), CancelRecurringTemplateUseCase(repo),
                ProcessDueRecurringTemplatesUseCase(repo, FakeRecurringOccurrenceRepository(), RecurringScheduleService(), create) { "test-id" },
                create,
            )
            advanceUntilIdle()
            var successes = 0
            vm.pause("missing") { successes++ }; advanceUntilIdle()
            assertEquals(0, successes)
            assertEquals("No se encontró la plantilla", vm.state.value.errorMessage)
            vm.resume("r1") { successes++ }; advanceUntilIdle()
            assertEquals(0, successes)
            assertEquals("No se puede reactivar esta plantilla", vm.state.value.errorMessage)
            vm.pause("r1") { successes++ }
            assertEquals(0, successes)
            advanceUntilIdle()
            assertEquals(1, successes)
            assertEquals(RecurringTemplateStatus.PAUSED, repo.getById("r1")?.status)
            vm.pause("r1") { successes++ }; advanceUntilIdle()
            assertEquals(1, successes)
            vm.resume("r1") { successes++ }; advanceUntilIdle()
            assertEquals(2, successes)
            assertEquals(RecurringTemplateStatus.ACTIVE, repo.getById("r1")?.status)
            vm.cancel("r1") { successes++ }; advanceUntilIdle()
            assertEquals(3, successes)
            assertEquals(RecurringTemplateStatus.CANCELLED, repo.getById("r1")?.status)
            vm.cancel("r1") { successes++ }; advanceUntilIdle()
            assertEquals(3, successes)
            assertEquals("No se puede cancelar esta plantilla", vm.state.value.errorMessage)
        } finally { Dispatchers.resetMain() }
    }
}
