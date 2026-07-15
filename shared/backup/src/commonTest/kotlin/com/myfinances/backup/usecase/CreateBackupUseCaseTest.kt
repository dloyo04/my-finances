package com.myfinances.backup.usecase

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.backup.data.dto.BACKUP_FORMAT_VERSION
import com.myfinances.backup.data.dto.BackupDocument
import com.myfinances.backup.service.BackupExportService
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.coroutines.test.runTest
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class CreateBackupUseCaseTest {

    private val usd = CurrencyCode("USD")

    private class FixedClock(private val instant: Instant) : kotlin.time.Clock {
        override fun now(): Instant = instant
    }

    private fun useCase(
        accounts: List<Account> = emptyList(),
        categories: List<Category> = emptyList(),
        appVersion: String = "1.0.0",
        createdAt: Instant = Instant.parse("2026-07-09T12:00:00Z"),
    ) = CreateBackupUseCase(
        accountRepository = FakeAccountRepository(accounts),
        ledgerEntryRepository = FakeLedgerEntryRepository(),
        categoryRepository = FakeCategoryRepository(categories),
        incomeSourceRepository = FakeIncomeSourceRepository(),
        recurringTemplateRepository = FakeRecurringTemplateRepository(),
        recurringOccurrenceRepository = FakeRecurringOccurrenceRepository(),
        budgetRepository = FakeBudgetRepository(),
        savingsGoalRepository = FakeSavingsGoalRepository(),
        goalContributionRepository = FakeGoalContributionRepository(),
        exportService = BackupExportService(),
        appVersion = appVersion,
        clock = FixedClock(createdAt),
    )

    @Test
    fun `invoke returns a JSON bundle whose manifest carries the given app version and creation time`() = runTest {
        val createdAt = Instant.parse("2026-07-09T12:00:00Z")
        val result = useCase(appVersion = "2.4.1", createdAt = createdAt).invoke()

        val document = Json.decodeFromString<BackupDocument>(result)

        assertEquals(BACKUP_FORMAT_VERSION, document.manifest.backupFormatVersion)
        assertEquals("2.4.1", document.manifest.appVersion)
        assertEquals(createdAt, document.manifest.createdAt)
    }

    @Test
    fun `invoke reads every in-scope repository and maps it into the bundle`() = runTest {
        val account = Account(
            id = "acc-1",
            name = "Checking",
            accountType = AccountType.CASH,
            currency = usd,
            openingBalance = Money(BigDecimal.parseString("100"), usd),
            openingDate = LocalDate(2026, 1, 1),
        )
        val category = Category(id = "cat-1", name = "Groceries", kind = CategoryKind.EXPENSE)

        val result = useCase(accounts = listOf(account), categories = listOf(category)).invoke()

        val document = Json.decodeFromString<BackupDocument>(result)
        assertEquals(listOf("acc-1"), document.ledger.accounts.map { it.id })
        assertEquals(listOf("cat-1"), document.categorization.categories.map { it.id })
        assertEquals(1, document.manifest.entityCounts["accounts"])
        assertEquals(1, document.manifest.entityCounts["categories"])
    }
}
