package com.nomoney.backup.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.nomoney.backup.data.dto.AccountDto
import com.nomoney.backup.data.dto.BACKUP_FORMAT_VERSION
import com.nomoney.backup.data.dto.BackupDocument
import com.nomoney.backup.data.dto.BackupManifest
import com.nomoney.backup.data.dto.BudgetsPayload
import com.nomoney.backup.data.dto.CategorizationPayload
import com.nomoney.backup.data.dto.CategoryDto
import com.nomoney.backup.data.dto.GoalsPayload
import com.nomoney.backup.data.dto.LedgerPayload
import com.nomoney.backup.data.dto.MoneyDto
import com.nomoney.backup.data.dto.RecurringPayload
import com.nomoney.backup.data.dto.SourcesPayload
import com.nomoney.backup.domain.BackupValidationException
import com.nomoney.backup.domain.RestoreModule
import com.nomoney.backup.domain.RestoreResult
import com.nomoney.backup.domain.UnsupportedBackupVersionException
import com.nomoney.backup.service.BackupCodec
import com.nomoney.backup.service.BackupExportService
import com.nomoney.backup.service.BackupValidationService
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

        private fun createBackupUseCase(
            readDebts: suspend () -> Pair<List<com.nomoney.ledger.repository.StoredDebtCommitment>, List<com.nomoney.ledger.domain.DebtMovement>>,
        ) = CreateBackupUseCase(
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
            readDebts = readDebts,
        )

        fun useCase(
            readDebts: suspend () -> Pair<List<com.nomoney.ledger.repository.StoredDebtCommitment>, List<com.nomoney.ledger.domain.DebtMovement>> = {
                emptyList<com.nomoney.ledger.repository.StoredDebtCommitment>() to emptyList()
            },
        ) = RestoreBackupUseCase(
            validationService = BackupValidationService(),
            createBackupUseCase = createBackupUseCase(readDebts),
            ledgerBackupWriter = ledger,
            categorizationBackupWriter = categorization,
            sourcesBackupWriter = sources,
            recurringBackupWriter = recurring,
            budgetsBackupWriter = budgets,
            goalsBackupWriter = goals,
        )
    }

    @Test
    fun `safety snapshot failure blocks replacement before categories or any other module changes`() = runTest {
        val writers = Writers()
        val restore = writers.useCase(readDebts = { throw BackupValidationException("safety snapshot read failed") })
        assertFailsWith<BackupValidationException> {
            restore(BackupCodec.encode(emptyDocument()), confirmMissingMetadata = true)
        }
        assertEquals(0, writers.ledger.replaceAllCallCount)
        assertEquals(0, writers.categorization.replaceAllCallCount)
        assertEquals(0, writers.sources.replaceAllCallCount)
        assertEquals(0, writers.recurring.replaceAllCallCount)
        assertEquals(0, writers.budgets.replaceAllCallCount)
        assertEquals(0, writers.goals.replaceAllCallCount)
    }

    @Test
    fun `unsupported debt links cannot be silently discarded even after metadata confirmation`() = runTest {
        val writers = Writers()
        val json = BackupCodec.encode(emptyDocument()).replace(
            "\"entries\":[]", """"entries":[],"debtMovements":[{"id":"orphan"}]""",
        )
        assertFailsWith<BackupValidationException> {
            writers.useCase().invoke(json, confirmMissingMetadata = true)
        }
        assertEquals(0, writers.ledger.replaceAllCallCount)
        assertEquals(0, writers.categorization.replaceAllCallCount)
        assertEquals(0, writers.sources.replaceAllCallCount)
        assertEquals(0, writers.recurring.replaceAllCallCount)
        assertEquals(0, writers.budgets.replaceAllCallCount)
        assertEquals(0, writers.goals.replaceAllCallCount)
    }

    @Test
    fun `commitments and cross currency debt movements round trip through export and restore`() = runTest {
        val usd = com.nomoney.money.CurrencyCode("USD")
        val ves = com.nomoney.money.CurrencyCode("VES")
        val account = com.nomoney.ledger.domain.Account(
            id = "acc-ves",
            name = "Banco VES",
            accountType = com.nomoney.ledger.domain.AccountType.BANK,
            currency = ves,
            openingBalance = com.nomoney.money.Money.zero(ves),
            openingDate = LocalDate(2026, 1, 1),
        )
        val commitment = com.nomoney.ledger.domain.DebtCommitment(
            id = "debt-1",
            direction = com.nomoney.ledger.domain.DebtDirection.OWE,
            counterpartyName = "Gabriela",
            promised = com.nomoney.money.Money(BigDecimal.parseString("50.00"), usd),
        )
        val movement = com.nomoney.ledger.domain.DebtMovement(
            id = "move-1",
            commitmentId = "debt-1",
            ledgerEntryId = "entry-1",
            kind = com.nomoney.ledger.domain.DebtMovementKind.DELIVERY,
            actualAmount = com.nomoney.money.Money(BigDecimal.parseString("1000.00"), ves),
            commitmentAmount = com.nomoney.money.Money(BigDecimal.parseString("20.00"), usd),
            confirmedRate = com.nomoney.ledger.domain.ConfirmedDebtRate(
                baseCurrency = ves,
                quoteCurrency = usd,
                rate = BigDecimal.parseString("0.02"),
            ),
        )
        val entry = com.nomoney.ledger.domain.LedgerEntry(
            id = "entry-1",
            entryType = com.nomoney.ledger.domain.EntryType.INCOME,
            postings = listOf(
                com.nomoney.ledger.domain.Posting(
                    id = "post-1",
                    ledgerEntryId = "entry-1",
                    accountId = "acc-ves",
                    amount = BigDecimal.parseString("1000.00"),
                    currency = ves,
                ),
            ),
            occurredAt = Instant.parse("2026-07-09T00:00:00Z"),
            recordedAt = Instant.parse("2026-07-09T00:00:00Z"),
        )
        val storedCommitment = com.nomoney.ledger.repository.StoredDebtCommitment(
            com.nomoney.ledger.domain.Profile.DEFAULT_PROFILE_ID,
            commitment,
        )
        val snapshot = com.nomoney.backup.domain.BackupSnapshot(
            accounts = listOf(account),
            ledgerEntries = listOf(entry),
            categories = emptyList(),
            incomeSources = emptyList(),
            recurringTemplates = emptyList(),
            recurringOccurrences = emptyList(),
            budgets = emptyList(),
            savingsGoals = emptyList(),
            goalContributions = emptyList(),
            debtCommitments = listOf(storedCommitment),
            debtMovements = listOf(movement),
        )
        val encoded = BackupCodec.encode(
            BackupExportService().export(snapshot, "1.0.0", Instant.parse("2026-07-09T00:00:00Z")),
        )

        val writers = Writers()
        val result = writers.useCase(readDebts = { listOf(storedCommitment) to listOf(movement) }).invoke(encoded)
        assertEquals(RestoreResult.Success, result)
        assertEquals(listOf("debt-1"), writers.ledger.debtCommitments.map { it.commitment.id })
        assertEquals(listOf("move-1"), writers.ledger.debtMovements.map { it.id })

        val crossProfileSnapshot = snapshot.copy(
            profiles = listOf(
                com.nomoney.ledger.domain.Profile(id = "other-profile", name = "Otro"),
            ),
            debtCommitments = listOf(
                com.nomoney.ledger.repository.StoredDebtCommitment("other-profile", commitment),
            ),
        )
        val mismatchedEncoded = BackupCodec.encode(
            BackupExportService().export(crossProfileSnapshot, "1.0.0", Instant.parse("2026-07-09T00:00:00Z")),
        )
        val cleanWriters = Writers()
        assertFailsWith<BackupValidationException> {
            cleanWriters.useCase().invoke(mismatchedEncoded)
        }
        assertEquals(0, cleanWriters.ledger.replaceAllCallCount)
        assertEquals(0, cleanWriters.categorization.replaceAllCallCount)
    }

    @Test
    fun `legacy data requires confirmation before any module can write`() = runTest {
        val writers = Writers()
        val legacy = emptyDocument().let { it.copy(manifest = it.manifest.copy(backupFormatVersion = 1)) }
        val json = BackupCodec.encode(legacy)
        val restore = writers.useCase()
        assertTrue(restore.requiresMetadataConfirmation(json))
        assertFailsWith<com.nomoney.backup.domain.MissingLedgerMetadataConfirmationException> {
            restore(json)
        }
        assertEquals(0, writers.ledger.replaceAllCallCount)
        assertEquals(0, writers.categorization.replaceAllCallCount)
        assertEquals(0, writers.sources.replaceAllCallCount)
        assertEquals(0, writers.recurring.replaceAllCallCount)
        assertEquals(0, writers.budgets.replaceAllCallCount)
        assertEquals(0, writers.goals.replaceAllCallCount)
        assertEquals(RestoreResult.Success, restore(json, confirmMissingMetadata = true))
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
