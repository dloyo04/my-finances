package com.myfinances.backup.data.serialization

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BigDecimalSerializerTest {

    @Test
    fun `high precision value round-trips exactly`() {
        val original = BigDecimal.parseString("1.12345678")

        val encoded = Json.encodeToString(BigDecimalSerializer, original)
        val decoded = Json.decodeFromString(BigDecimalSerializer, encoded)

        assertEquals(0, original.compareTo(decoded))
    }

    @Test
    fun `whole and fractional currency amounts round-trip exactly`() {
        val values = listOf("19.99", "0.00000001", "1000000", "-42.50")

        for (raw in values) {
            val original = BigDecimal.parseString(raw)
            val encoded = Json.encodeToString(BigDecimalSerializer, original)
            val decoded = Json.decodeFromString(BigDecimalSerializer, encoded)
            assertEquals(0, original.compareTo(decoded), "expected $raw to round-trip exactly")
        }
    }

    @Test
    fun `encoded form is a JSON string and never a JSON number`() {
        val encoded = Json.encodeToString(BigDecimalSerializer, BigDecimal.parseString("19.99"))

        assertTrue(encoded.startsWith("\"") && encoded.endsWith("\""), "expected a quoted string, got $encoded")
    }
}
