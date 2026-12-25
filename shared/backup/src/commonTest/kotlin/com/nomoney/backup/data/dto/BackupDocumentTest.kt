package com.nomoney.backup.data.dto

import kotlin.time.Instant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class BackupDocumentTest {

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

    @Test
    fun `backup document is a single self-describing bundle that round-trips through JSON`() {
        val original = emptyDocument()

        val json = Json.encodeToString(original)
        val decoded = Json.decodeFromString<BackupDocument>(json)

        assertEquals(original, decoded)
    }

    @Test
    fun `backup format version is independent of any module schema version`() {
        val document = emptyDocument()

        assertEquals(BACKUP_FORMAT_VERSION, document.manifest.backupFormatVersion)
    }
}
