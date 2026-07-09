package com.myfinances.backup.service

import com.myfinances.backup.data.dto.BACKUP_FORMAT_VERSION
import com.myfinances.backup.data.dto.BackupDocument
import com.myfinances.backup.data.dto.BackupManifest
import com.myfinances.backup.data.dto.BudgetsPayload
import com.myfinances.backup.data.dto.CategorizationPayload
import com.myfinances.backup.data.dto.GoalsPayload
import com.myfinances.backup.data.dto.LedgerPayload
import com.myfinances.backup.data.dto.RecurringPayload
import com.myfinances.backup.data.dto.SourcesPayload
import kotlinx.datetime.Instant
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class BackupCodecTest {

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
    fun `encode then decode round-trips to an equal document`() {
        val original = emptyDocument()

        val json = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(json)

        assertEquals(original, decoded)
    }

    @Test
    fun `decode throws on malformed JSON instead of returning a partial document`() {
        assertFailsWith<SerializationException> {
            BackupCodec.decode("{ not valid json")
        }
    }
}
