package com.nomoney.android.notifications

import android.app.Application
import java.util.UUID

/** Robolectric has no AndroidKeyStore. Only an opaque handle is persisted in these tests. */
internal class DraftTestApplication : Application(), DraftProtection {
    private val blobs = mutableMapOf<String, ByteArray>()

    var canProtect = true

    override fun seal(bytes: ByteArray): String {
        check(canProtect)
        return UUID.randomUUID().toString().also { blobs[it] = bytes }
    }

    override fun open(blob: String): ByteArray = blobs.getValue(blob)
}
