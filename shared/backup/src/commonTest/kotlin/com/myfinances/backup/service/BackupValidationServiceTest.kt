package com.myfinances.backup.service

import com.myfinances.backup.data.dto.AccountDto
import com.myfinances.backup.data.dto.BACKUP_FORMAT_VERSION
import com.myfinances.backup.data.dto.BackupDocument
import com.myfinances.backup.data.dto.BackupManifest
import com.myfinances.backup.data.dto.BudgetDto
import com.myfinances.backup.data.dto.BudgetsPayload
import com.myfinances.backup.data.dto.CategorizationPayload
import com.myfinances.backup.data.dto.CategoryDto
import com.myfinances.backup.data.dto.GoalContributionDto
import com.myfinances.backup.data.dto.GoalsPayload
import com.myfinances.backup.data.dto.IncomeSourceDto
import com.myfinances.backup.data.dto.LedgerEntryDto
import com.myfinances.backup.data.dto.LedgerPayload
import com.myfinances.backup.data.dto.MoneyDto
import com.myfinances.backup.data.dto.PostingDto
import com.myfinances.backup.data.dto.RecurringOccurrenceDto
import com.myfinances.backup.data.dto.RecurringPayload
import com.myfinances.backup.data.dto.RecurringTemplateDto
import com.myfinances.backup.data.dto.SavingsGoalDto
import com.myfinances.backup.data.dto.SourcesPayload
import com.myfinances.backup.domain.BackupValidationException
import com.myfinances.backup.domain.UnsupportedBackupVersionException
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupValidationServiceTest {

    private val validationService = BackupValidationService()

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

    private fun incomeSourceDto(id: String) = IncomeSourceDto(id = id, name = "Salary")

    private fun ledgerEntryDto(id: String) = LedgerEntryDto(
        id = id,
        entryType = "EXPENSE",
        postings = emptyList(),
        occurredAt = Instant.parse("2026-01-01T00:00:00Z"),
        recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
        reconciliationStatus = "UNRECONCILED",
        sourceOfEntry = "MANUAL",
    )

    private fun recurringTemplateDto(id: String) = RecurringTemplateDto(
        id = id,
        name = "Rent",
        amount = MoneyDto(BigDecimal.parseString("1000"), "USD"),
        startDate = LocalDate(2026, 1, 1),
        frequency = "MONTHLY",
        status = "ACTIVE",
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    private fun recurringOccurrenceDto(id: String) = RecurringOccurrenceDto(
        id = id,
        templateId = "missing-template",
        scheduledDate = LocalDate(2026, 1, 1),
        status = "PENDING",
    )

    private fun savingsGoalDto(id: String) = SavingsGoalDto(
        id = id,
        name = "Emergency fund",
        targetAmount = MoneyDto(BigDecimal.parseString("1000"), "USD"),
        currentAmount = MoneyDto(BigDecimal.parseString("0"), "USD"),
    )

    private fun budgetDto(id: String) = BudgetDto(
        id = id,
        categoryId = "missing-category",
        month = LocalDate(2026, 1, 1),
        limit = MoneyDto(BigDecimal.parseString("500"), "USD"),
    )

    private fun goalContributionDto(id: String) = GoalContributionDto(
        id = id,
        goalId = "missing-goal",
        delta = MoneyDto(BigDecimal.parseString("50"), "USD"),
        source = "MANUAL",
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
    )

    @Test
    fun `validate accepts an empty bundle and returns an empty restore plan`() {
        val plan = validationService.validate(emptyDocument())

        assertEquals(emptyList(), plan.accounts)
        assertEquals(emptyList(), plan.categories)
    }

    @Test
    fun `validate rejects a bundle whose manifest declares an unsupported format version`() {
        val document = emptyDocument().copy(
            manifest = emptyDocument().manifest.copy(backupFormatVersion = 999),
        )

        assertFailsWith<UnsupportedBackupVersionException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate carries every known account through into the restore plan`() {
        val document = emptyDocument().copy(
            ledger = LedgerPayload(accounts = listOf(accountDto("acc-1")), entries = emptyList()),
            manifest = emptyDocument().manifest.copy(entityCounts = mapOf("accounts" to 1)),
        )

        val plan = validationService.validate(document)

        assertEquals(listOf("acc-1"), plan.accounts.map { it.id })
    }

    @Test
    fun `validate rejects a ledger entry posting that references an unknown account`() {
        val entry = LedgerEntryDto(
            id = "e1",
            entryType = "EXPENSE",
            postings = listOf(
                PostingDto(id = "p1", ledgerEntryId = "e1", accountId = "missing-account", amount = BigDecimal.parseString("-10"), currency = "USD"),
            ),
            occurredAt = Instant.parse("2026-01-01T00:00:00Z"),
            recordedAt = Instant.parse("2026-01-01T00:00:00Z"),
            reconciliationStatus = "UNRECONCILED",
            sourceOfEntry = "MANUAL",
        )
        val document = emptyDocument().copy(
            ledger = LedgerPayload(accounts = emptyList(), entries = listOf(entry)),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a budget that references an unknown category`() {
        val budget = BudgetDto(
            id = "b1",
            categoryId = "missing-category",
            month = LocalDate(2026, 1, 1),
            limit = MoneyDto(BigDecimal.parseString("500"), "USD"),
        )
        val document = emptyDocument().copy(budgets = BudgetsPayload(budgets = listOf(budget)))

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate wraps a domain invariant failure instead of leaking a raw domain exception`() {
        val blankNameCategory = CategoryDto(id = "cat-1", name = "   ", kind = "EXPENSE")
        val document = emptyDocument().copy(
            categorization = CategorizationPayload(categories = listOf(blankNameCategory)),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate account id`() {
        val document = emptyDocument().copy(
            ledger = LedgerPayload(accounts = listOf(accountDto("acc-1"), accountDto("acc-1")), entries = emptyList()),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate category id`() {
        val category = CategoryDto(id = "cat-1", name = "Groceries", kind = "EXPENSE")
        val document = emptyDocument().copy(
            categorization = CategorizationPayload(categories = listOf(category, category)),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate income source id`() {
        val document = emptyDocument().copy(
            sources = SourcesPayload(sources = listOf(incomeSourceDto("src-1"), incomeSourceDto("src-1"))),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate ledger entry id`() {
        val document = emptyDocument().copy(
            ledger = LedgerPayload(
                accounts = emptyList(),
                entries = listOf(ledgerEntryDto("entry-1"), ledgerEntryDto("entry-1")),
            ),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate recurring template id`() {
        val document = emptyDocument().copy(
            recurring = RecurringPayload(
                templates = listOf(recurringTemplateDto("tmpl-1"), recurringTemplateDto("tmpl-1")),
                occurrences = emptyList(),
            ),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate recurring occurrence id`() {
        val document = emptyDocument().copy(
            recurring = RecurringPayload(
                templates = emptyList(),
                occurrences = listOf(recurringOccurrenceDto("occ-1"), recurringOccurrenceDto("occ-1")),
            ),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate budget id`() {
        val document = emptyDocument().copy(
            budgets = BudgetsPayload(budgets = listOf(budgetDto("budget-1"), budgetDto("budget-1"))),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate savings goal id`() {
        val document = emptyDocument().copy(
            goals = GoalsPayload(goals = listOf(savingsGoalDto("goal-1"), savingsGoalDto("goal-1")), contributions = emptyList()),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle with a duplicate goal contribution id`() {
        val document = emptyDocument().copy(
            goals = GoalsPayload(
                goals = emptyList(),
                contributions = listOf(goalContributionDto("contrib-1"), goalContributionDto("contrib-1")),
            ),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate rejects a bundle whose manifest entity count does not match the actual payload size`() {
        val document = emptyDocument().copy(
            ledger = LedgerPayload(accounts = listOf(accountDto("acc-1")), entries = emptyList()),
            manifest = emptyDocument().manifest.copy(entityCounts = mapOf("accounts" to 0)),
        )

        assertFailsWith<BackupValidationException> {
            validationService.validate(document)
        }
    }

    @Test
    fun `validate accepts a bundle whose manifest entity count matches the actual payload size`() {
        val document = emptyDocument().copy(
            ledger = LedgerPayload(accounts = listOf(accountDto("acc-1")), entries = emptyList()),
            manifest = emptyDocument().manifest.copy(entityCounts = mapOf("accounts" to 1)),
        )

        val plan = validationService.validate(document)

        assertEquals(listOf("acc-1"), plan.accounts.map { it.id })
    }
}
