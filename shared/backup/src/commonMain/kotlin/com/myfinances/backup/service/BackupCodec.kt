package com.myfinances.backup.service

import com.myfinances.backup.data.dto.BackupDocument
import com.myfinances.backup.domain.BackupValidationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

    fun encode(document: BackupDocument): String = json.encodeToString(document)

    @Throws(BackupValidationException::class)
    fun decode(source: String): BackupDocument = try {
        json.decodeFromString(source)
    } catch (e: SerializationException) {
        throw BackupValidationException("backup bundle is not valid JSON or has an unexpected shape: ${e.message}", e)
    }
}
