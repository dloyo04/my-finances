package com.myfinances.backup.service

import com.myfinances.backup.data.dto.BackupDocument
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Turns a [BackupDocument] into a portable JSON string and back. Pure string transform —
 * no file, no clipboard, no platform storage API. [decode] throws
 * [kotlinx.serialization.SerializationException] on malformed or structurally invalid
 * JSON rather than returning a partially-populated document, so callers never have to
 * guess whether a decoded bundle is trustworthy.
 */
object BackupCodec {

    private val json = Json {
        // a backup produced by a newer app version may carry fields this version doesn't
        // know about yet; ignoring them keeps older builds able to at least attempt a
        // restore instead of hard-failing on every unknown key
        ignoreUnknownKeys = true
    }

    fun encode(document: BackupDocument): String = json.encodeToString(document)

    @Throws(SerializationException::class)
    fun decode(source: String): BackupDocument = json.decodeFromString(source)
}
