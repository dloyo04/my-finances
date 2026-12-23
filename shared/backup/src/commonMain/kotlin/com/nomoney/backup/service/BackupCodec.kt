package com.nomoney.backup.service

import com.nomoney.backup.data.dto.BackupDocument
import com.nomoney.backup.domain.BackupValidationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Turns a [BackupDocument] into a portable JSON string and back. Pure string transform —
 * no file, no clipboard, no platform storage API. [decode] throws
 * [BackupValidationException] on malformed or structurally invalid JSON rather than
 * returning a partially-populated document, so callers never have to guess whether a
 * decoded bundle is trustworthy — and so a caller only ever has to catch ONE exception
 * type for "this is not a usable backup bundle", whether the bundle failed to parse here
 * or failed a cross-reference check in [BackupValidationService].
 */
object BackupCodec {

    private val json = Json {
        // a backup produced by a newer app version may carry fields this version doesn't
        // know about yet; ignoring them keeps older builds able to at least attempt a
        // restore instead of hard-failing on every unknown key
        ignoreUnknownKeys = true
    }

    fun encode(document: BackupDocument): String {
        val entries = document.ledger.entries
        if (entries.all { it.debtInfoKnown }) return json.encodeToString(document)
        val root = json.encodeToJsonElement(document).jsonObject
        val ledger = root.getValue("ledger").jsonObject
        val encoded = ledger.getValue("entries").jsonArray.mapIndexed { index, element ->
            val entry = entries[index]
            if (entry.debtInfoKnown) element else {
                require(entry.debtInfo == null) { "Cannot omit a recorded debt" }
                JsonObject(element.jsonObject - "debtInfo")
            }
        }
        val payload = JsonObject(ledger + ("entries" to JsonArray(encoded)))
        return JsonObject(root + ("ledger" to payload)).toString()
    }

    fun lacksLedgerMetadata(document: BackupDocument): Boolean =
        document.manifest.backupFormatVersion == 1 ||
            document.ledger.entries.any { it.tags == null || !it.debtInfoKnown }

    @Throws(BackupValidationException::class)
    fun decode(source: String): BackupDocument = try {
        val root = json.parseToJsonElement(source)
        val document = json.decodeFromJsonElement<BackupDocument>(root)
        // Only the wire format distinguishes an omitted field from an explicit no-debt value.
        val ledger = root.jsonObject.getValue("ledger").jsonObject
        val raw = ledger.getValue("entries").jsonArray
        val entries = document.ledger.entries.mapIndexed { index, entry ->
            if ("debtInfo" in raw[index].jsonObject) entry else entry.copy(debtInfoKnown = false)
        }
        document.copy(ledger = document.ledger.copy(entries = entries))
    } catch (e: SerializationException) {
        throw BackupValidationException("backup bundle is not valid JSON or has an unexpected shape: ${e.message}", e)
    }
}
