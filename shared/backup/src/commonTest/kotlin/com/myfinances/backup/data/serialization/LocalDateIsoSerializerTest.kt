package com.myfinances.backup.data.serialization

import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalDateIsoSerializerTest {

    @Test
    fun `local date round-trips through ISO-8601`() {
        val original = LocalDate(2026, 7, 9)

        val encoded = Json.encodeToString(LocalDateIsoSerializer, original)
        val decoded = Json.decodeFromString(LocalDateIsoSerializer, encoded)

        assertEquals(original, decoded)
    }
}
