package com.myfinances.backup.data.serialization

import kotlinx.datetime.Instant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class InstantIsoSerializerTest {

    @Test
    fun `instant round-trips through ISO-8601`() {
        val original = Instant.parse("2026-07-09T08:30:00Z")

        val encoded = Json.encodeToString(InstantIsoSerializer, original)
        val decoded = Json.decodeFromString(InstantIsoSerializer, encoded)

        assertEquals(original, decoded)
    }
}
