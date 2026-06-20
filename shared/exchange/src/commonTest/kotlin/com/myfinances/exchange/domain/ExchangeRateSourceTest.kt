package com.myfinances.exchange.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertNotNull

class ExchangeRateSourceTest {

    @Test
    fun `source with valid name is created successfully`() {
        val source = ExchangeRateSource(id = "1", name = "BCV")
        assertEquals("1", source.id)
        assertEquals("BCV", source.name)
        assertNull(source.note)
        assertNull(source.archivedAt)
    }

    @Test
    fun `source with note is created successfully`() {
        val source = ExchangeRateSource(id = "2", name = "Paralelo", note = "Street rate")
        assertEquals("Street rate", source.note)
    }

    @Test
    fun `source with empty name throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            ExchangeRateSource(id = "1", name = "")
        }
    }

    @Test
    fun `source with blank name throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            ExchangeRateSource(id = "1", name = "   ")
        }
    }

    @Test
    fun `source can be soft-deleted via archivedAt`() {
        val archived = ExchangeRateSource(
            id = "1",
            name = "OldSource",
            archivedAt = kotlinx.datetime.LocalDate(2024, 1, 1),
        )
        assertNotNull(archived.archivedAt)
    }
}
