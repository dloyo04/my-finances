package com.nomoney.backup.service

import com.nomoney.backup.data.dto.BACKUP_FORMAT_VERSION
import com.nomoney.backup.data.dto.BackupDocument
import com.nomoney.backup.data.dto.BackupManifest
import com.nomoney.backup.data.dto.BudgetsPayload
import com.nomoney.backup.data.dto.CategorizationPayload
import com.nomoney.backup.data.dto.GoalsPayload
import com.nomoney.backup.data.dto.LedgerPayload
import com.nomoney.backup.data.dto.RecurringPayload
import com.nomoney.backup.data.dto.SourcesPayload
import com.nomoney.backup.data.mapper.toDomain
import com.nomoney.backup.data.mapper.toDto
import com.nomoney.backup.domain.BackupValidationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.time.Instant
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

    private fun mixedSource(): String {
        val timestamp = "2026-07-09T00:00:00Z"
        fun entry(id: String, metadata: String) = """{"id":"$id","entryType":"INCOME",
            "postings":[{"id":"post-$id","ledgerEntryId":"$id","accountId":"account","amount":"10","currency":"USD"}],
            "occurredAt":"$timestamp","recordedAt":"$timestamp","reconciliationStatus":"UNRECONCILED",
            "sourceOfEntry":"MANUAL",$metadata}"""
        val entries = listOf(entry("a", """"tags":[]"""), entry("b", """"debtInfo":null"""))
        return BackupCodec.encode(emptyDocument()).replace("\"entries\":[]", "\"entries\":$entries")
    }

    @Test
    fun `unknown debt stays absent while an explicit empty tag list survives`() {
        val result = BackupCodec.encode(BackupCodec.decode(mixedSource()))
        val first = Json.parseToJsonElement(result).jsonObject.getValue("ledger").jsonObject
            .getValue("entries").jsonArray.first().jsonObject
        assertEquals("[]", first.getValue("tags").toString())
        assertEquals(false, first.containsKey("debtInfo"))
    }

    @Test
    fun `unknown tags stay absent while explicit no debt survives`() {
        val result = BackupCodec.encode(BackupCodec.decode(mixedSource()))
        val second = Json.parseToJsonElement(result).jsonObject.getValue("ledger").jsonObject
            .getValue("entries").jsonArray.last().jsonObject
        assertEquals("null", second.getValue("debtInfo").toString())
        assertEquals(false, second.containsKey("tags"))
    }

    @Test
    fun `unrelated ledger edits retain unknown fields independently on export`() {
        val original = BackupCodec.decode(mixedSource())
        val edited = original.ledger.entries.map { it.toDomain().copy(note = "edit").toDto() }
        val result = BackupCodec.encode(original.copy(ledger = original.ledger.copy(entries = edited)))
        val entries = Json.parseToJsonElement(result).jsonObject.getValue("ledger").jsonObject
            .getValue("entries").jsonArray.map { it.jsonObject }
        assertEquals(listOf(false, true), entries.map { "debtInfo" in it })
        assertEquals(listOf(true, false), entries.map { "tags" in it })
        assertEquals(true, BackupCodec.lacksLedgerMetadata(BackupCodec.decode(result)))
    }

    @Test
    fun `commitment revision and archive timestamp survive backup decoding and encoding`() {
        val source = BackupCodec.encode(emptyDocument()).replace(
            "\"entries\":[]",
            "\"entries\":[],\"debtCommitments\":[{\"id\":\"debt\",\"profileId\":\"profile\",\"direction\":\"OWE\",\"counterpartyName\":\"Alex\",\"promisedAmount\":\"10.25\",\"currency\":\"USD\",\"revision\":3,\"archivedAt\":\"2026-07-09T00:00:00Z\"}]", 
        )
        val record = BackupCodec.decode(source).ledger.debtCommitments.single().toDomain()
        val result = BackupCodec.encode(emptyDocument().let { it.copy(ledger = it.ledger.copy(debtCommitments = listOf(record.toDto()))) })
        val debt = Json.parseToJsonElement(result).jsonObject.getValue("ledger").jsonObject
            .getValue("debtCommitments").jsonArray.single().jsonObject
        assertEquals("3", debt.getValue("revision").toString())
        assertEquals("\"2026-07-09T00:00:00Z\"", debt.getValue("archivedAt").toString())
    }

    @Test
    fun `encode then decode round-trips to an equal document`() {
        val original = emptyDocument()

        val json = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(json)

        assertEquals(original, decoded)
    }

    @Test
    fun `decode throws the unified backup validation exception on malformed JSON instead of a raw serialization exception`() {
        assertFailsWith<BackupValidationException> {
            BackupCodec.decode("{ not valid json")
        }
    }

    @Test
    fun `decode succeeds and preserves known fields when the JSON carries an unknown extra field`() {
        val original = emptyDocument()
        val json = BackupCodec.encode(original)
        val jsonWithExtraField = json.replaceFirst("{", "{\"futureField\":\"from-a-newer-app-version\",")

        val decoded = BackupCodec.decode(jsonWithExtraField)

        assertEquals(original, decoded)
    }
}
