package com.myfinances.backup.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.backup.data.dto.AccountDto
import com.myfinances.backup.data.dto.BACKUP_FORMAT_VERSION
import com.myfinances.backup.data.dto.BackupDocument
import com.myfinances.backup.data.dto.BackupManifest
import com.myfinances.backup.data.dto.BudgetsPayload
import com.myfinances.backup.data.dto.CategorizationPayload
import com.myfinances.backup.data.dto.CategoryDto
import com.myfinances.backup.data.dto.GoalsPayload
import com.myfinances.backup.data.dto.LedgerPayload
import com.myfinances.backup.data.dto.MoneyDto
import com.myfinances.backup.data.dto.RecurringPayload
import com.myfinances.backup.data.dto.SourcesPayload
import com.myfinances.backup.domain.BackupValidationException
import com.myfinances.backup.domain.RestoreModule
import com.myfinances.backup.domain.RestoreResult
import com.myfinances.backup.domain.UnsupportedBackupVersionException
import com.myfinances.backup.service.BackupCodec
import com.myfinances.backup.service.BackupExportService
import com.myfinances.backup.service.BackupValidationService
import kotlinx.coroutines.test.runTest
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RestoreBackupUseCaseTest {

    private fun emptyDocument(): BackupDocument = BackupDocument(
        manifest = BackupManifest(
            backupFormatVersion = BACKUP_FORMAT_VERSION,
            appVersion = "1.0.0",
            createdAt = Instant.parse("2026-07-09T00:00:00Z"),
            entityCounts = mapOf("accounts" to 0),
        ),
        ledger = LedgerPayload(accounts = emptyList(), entries = emptyList()),
        categorization = CategorizationPayload(categories = emptyList()),
        sources = SourcesPayload(sources = emptyList()),
        recurring = RecurringPayload(templates = emptyList(), occurrences = emptyList()),
        budgets = BudgetsPayload(budgets = emptyList()),
        goals = GoalsPayload(goals = emptyList(), contributions = emptyList()),
    )

    private fun accountDto(id: String) = AccountDto(
        id = id,
        name = "Checking",
        accountType = "CASH",
        currency = "USD",
        openingBalance = MoneyDto(BigDecimal.parseString("100"), "USD"),
        openingDate = LocalDate(2026, 1, 1),
    )

    private class Writers {
        val ledger = FakeLedgerBackupWriter()
        val categorization = FakeCategorizationBackupWriter()
        val sources = FakeSourcesBackupWriter()
        val recurring = FakeRecurringBackupWriter()
        val budgets = FakeBudgetsBackupWriter()
        val goals = FakeGoalsBackupWriter()

        private fun createBackupUseCase() = CreateBackupUseCase(
            accountRepository = FakeAccountRepository(),
            ledgerEntryRepository = FakeLedgerEntryRepository(),
            categoryRepository = FakeCategoryRepository(),
            incomeSourceRepository = FakeIncomeSourceRepository(),
            recurringTemplateRepository = FakeRecurringTemplateRepository(),
            recurringOccurrenceRepository = FakeRecurringOccurrenceRepository(),
            budgetRepository = FakeBudgetRepository(),
            savingsGoalRepository = FakeSavingsGoalRepository(),
            goalContributionRepository = FakeGoalContributionRepository(),
            exportService = BackupExportService(),
            appVersion = "1.0.0",
            clock = Clock.System,
        )

        fun useCase() = RestoreBackupUseCase(
            validationService = BackupValidationService(),
            createBackupUseCase = createBackupUseCase(),
            ledgerBackupWriter = ledger,
            categorizationBackupWriter = categorization,
            sourcesBackupWriter = sources,
            recurringBackupWriter = recurring,
            budgetsBackupWriter = budgets,
            goalsBackupWriter = goals,
        )
    }

    @Test
    fun `invoke decodes then validates then writes an empty bundle to every writer`() = runTest {
        val writers = Writers()
        val json = BackupCodec.encode(emptyDocument())

        val result = writers.useCase().invoke(json)

        assertEquals(RestoreResult.Success, result)
        assertEquals(1, writers.ledger.replaceAllCallCount)
        assertEquals(1, writers.categorization.replaceAllCallCount)
        assertEquals(1, writers.sources.replaceAllCallCount)
        assertEquals(1, writers.recurring.replaceAllCallCount)
        assertEquals(1, writers.budgets.replaceAllCallCount)
        assertEquals(1, writers.goals.replaceAllCallCount)
    }

    @Test
    fun `invoke writes the validated accounts to the ledger writer`() = runTest {
        val writers = Writers()
        val document = emptyDocument().copy(
            ledger = LedgerPayload(accounts = listOf(accountDto("acc-1")), entries = emptyList()),
            manifest = emptyDocument().manifest.copy(entityCounts = mapOf("accounts" to 1)),
        )
        val json = BackupCodec.encode(document)

        writers.useCase().invoke(json)

        assertEquals(listOf("acc-1"), writers.ledger.accounts.map { it.id })
    }

    @Test
    fun `invoke returns Failed naming the module whose writer threw and carrying a safety snapshot`() = runTest {
        val writers = Writers()
        writers.ledger.failNextCalls = 1
        val json = BackupCodec.encode(emptyDocument())

        val result = writers.useCase().invoke(json)

        val failed = assertIs<RestoreResult.Failed>(result)
        assertEquals(RestoreModule.LEDGER, failed.failedModule)
        assertTrue(failed.safetySnapshot.isNotBlank())
        // writers before the failed one in the restore order already ran; writers after it
        // were never attempted
        assertEquals(1, writers.categorization.replaceAllCallCount)
        assertEquals(1, writers.sources.replaceAllCallCount)
        assertEquals(1, writers.ledger.replaceAllCallCount)
        assertEquals(0, writers.budgets.replaceAllCallCount)
        assertEquals(0, writers.recurring.replaceAllCallCount)
        assertEquals(0, writers.goals.replaceAllCallCount)
    }

    @Test
    fun `re-running restore with the same bundle after a mid-sequence failure completes successfully`() = runTest {
        val writers = Writers()
        writers.ledger.failNextCalls = 1
        val document = emptyDocument().copy(
            ledger = LedgerPayload(accounts = listOf(accountDto("acc-1")), entries = emptyList()),
            manifest = emptyDocument().manifest.copy(entityCounts = mapOf("accounts" to 1)),
        )
        val json = BackupCodec.encode(document)
        val useCase = writers.useCase()

        val firstResult = useCase.invoke(json)
        assertIs<RestoreResult.Failed>(firstResult)

        val secondResult = useCase.invoke(json)

        assertEquals(RestoreResult.Success, secondResult)
        assertEquals(listOf("acc-1"), writers.ledger.accounts.map { it.id })
        assertEquals(1, writers.budgets.replaceAllCallCount)
        assertEquals(1, writers.recurring.replaceAllCallCount)
        assertEquals(1, writers.goals.replaceAllCallCount)
    }

    @Test
    fun `invoke throws on malformed JSON and touches no writer`() = runTest {
        val writers = Writers()

        assertFailsWith<Exception> {
            writers.useCase().invoke("not json")
        }

        assertEquals(0, writers.ledger.replaceAllCallCount)
        assertEquals(0, writers.categorization.replaceAllCallCount)
    }

    @Test
    fun `invoke rejects an unsupported format version and touches no writer`() = runTest {
        val writers = Writers()
        val document = emptyDocument().copy(
            manifest = emptyDocument().manifest.copy(backupFormatVersion = 999),
        )
        val json = BackupCodec.encode(document)

        assertFailsWith<UnsupportedBackupVersionException> {
            writers.useCase().invoke(json)
        }

        assertEquals(0, writers.ledger.replaceAllCallCount)
        assertEquals(0, writers.categorization.replaceAllCallCount)
        assertEquals(0, writers.sources.replaceAllCallCount)
        assertEquals(0, writers.recurring.replaceAllCallCount)
        assertEquals(0, writers.budgets.replaceAllCallCount)
        assertEquals(0, writers.goals.replaceAllCallCount)
    }

    @Test
    fun `invoke rejects a bundle with a dangling reference and touches no writer`() = runTest {
        val writers = Writers()
        val blankNameCategory = CategoryDto(id = "cat-1", name = "   ", kind = "EXPENSE")
        val document = emptyDocument().copy(
            categorization = CategorizationPayload(categories = listOf(blankNameCategory)),
        )
        val json = BackupCodec.encode(document)

        assertFailsWith<BackupValidationException> {
            writers.useCase().invoke(json)
        }

        assertEquals(0, writers.ledger.replaceAllCallCount)
        assertEquals(0, writers.categorization.replaceAllCallCount)
    }
}
