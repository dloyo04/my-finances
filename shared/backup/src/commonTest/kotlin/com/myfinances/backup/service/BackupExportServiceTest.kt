package com.myfinances.backup.service

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.backup.data.dto.BACKUP_FORMAT_VERSION
import com.myfinances.backup.domain.BackupSnapshot
import com.myfinances.categorization.domain.Category
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackupExportServiceTest {

    private val usd = CurrencyCode("USD")
    private val exportService = BackupExportService()

    private fun emptySnapshot(): BackupSnapshot = BackupSnapshot(
        accounts = emptyList(),
        ledgerEntries = emptyList(),
        categories = emptyList(),
        incomeSources = emptyList(),
        recurringTemplates = emptyList(),
        recurringOccurrences = emptyList(),
        budgets = emptyList(),
        savingsGoals = emptyList(),
        goalContributions = emptyList(),
    )

    @Test
    fun `export stamps the manifest with the current backup format version, app version and creation time`() {
        val createdAt = Instant.parse("2026-07-09T12:00:00Z")

        val document = exportService.export(emptySnapshot(), appVersion = "1.2.3", createdAt = createdAt)

        assertEquals(BACKUP_FORMAT_VERSION, document.manifest.backupFormatVersion)
        assertEquals("1.2.3", document.manifest.appVersion)
        assertEquals(createdAt, document.manifest.createdAt)
    }

    @Test
    fun `export counts every entity kind in the manifest`() {
        val account = Account(
            id = "acc-1",
            name = "Checking",
            accountType = AccountType.CASH,
            currency = usd,
            openingBalance = Money(BigDecimal.parseString("100"), usd),
            openingDate = LocalDate(2026, 1, 1),
        )
        val category = Category(id = "cat-1", name = "Groceries", kind = CategoryKind.EXPENSE)
        val snapshot = emptySnapshot().copy(accounts = listOf(account), categories = listOf(category))

        val document = exportService.export(snapshot, appVersion = "1.0.0", createdAt = Instant.parse("2026-07-09T00:00:00Z"))

        assertEquals(1, document.manifest.entityCounts["accounts"]!!)
        assertEquals(1, document.manifest.entityCounts["categories"]!!)
        assertEquals(0, document.manifest.entityCounts["ledgerEntries"]!!)
    }

    @Test
    fun `export maps every domain module into its own payload section`() {
        val account = Account(
            id = "acc-1",
            name = "Checking",
            accountType = AccountType.CASH,
            currency = usd,
            openingBalance = Money(BigDecimal.parseString("100"), usd),
            openingDate = LocalDate(2026, 1, 1),
        )
        val snapshot = emptySnapshot().copy(accounts = listOf(account))

        val document = exportService.export(snapshot, appVersion = "1.0.0", createdAt = Instant.parse("2026-07-09T00:00:00Z"))

        assertEquals(1, document.ledger.accounts.size)
        assertEquals("acc-1", document.ledger.accounts.single().id)
        assertTrue(document.ledger.entries.isEmpty())
        assertTrue(document.categorization.categories.isEmpty())
        assertTrue(document.sources.sources.isEmpty())
        assertTrue(document.recurring.templates.isEmpty())
        assertTrue(document.budgets.budgets.isEmpty())
        assertTrue(document.goals.goals.isEmpty())
    }
}
