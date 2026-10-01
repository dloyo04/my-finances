package com.myfinances.exchange.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DefaultExchangeRateSourcesTest {

    @Test
    fun `default sources contain BCV`() {
        val sources = DefaultExchangeRateSources.all()
        val bcv = sources.find { it.name == "BCV" }
        assertNotNull(bcv)
        assertNotNull(bcv.id)
    }

    @Test
    fun `default sources contain Paralelo`() {
        val sources = DefaultExchangeRateSources.all()
        val paralelo = sources.find { it.name == "Paralelo" }
        assertNotNull(paralelo)
    }

    @Test
    fun `default sources contain Binance USDT`() {
        val sources = DefaultExchangeRateSources.all()
        val binance = sources.find { it.name == "Binance USDT" }
        assertNotNull(binance)
    }

    @Test
    fun `default sources contain EUR BCV`() {
        val sources = DefaultExchangeRateSources.all()
        val eurBcv = sources.find { it.name == "EUR BCV" }
        assertNotNull(eurBcv)
    }

    @Test
    fun `default sources have exactly 4 entries`() {
        val sources = DefaultExchangeRateSources.all()
        assertEquals(4, sources.size)
    }

    @Test
    fun `all default sources have non-empty unique ids`() {
        val sources = DefaultExchangeRateSources.all()
        val ids = sources.map { it.id }
        assertEquals(ids.size, ids.distinct().size, "IDs must be unique")
        assertTrue(ids.all { it.isNotBlank() }, "All IDs must be non-blank")
    }

    @Test
    fun `the official sources are the two BCV feeds`() {
        val byName = DefaultExchangeRateSources.all().associateBy { it.name }

        assertEquals(
            setOf(byName.getValue("BCV").id, byName.getValue("EUR BCV").id),
            DefaultExchangeRateSources.OFFICIAL_IDS,
        )
    }

    @Test
    fun `all default sources are not archived`() {
        val sources = DefaultExchangeRateSources.all()
        assertTrue(sources.all { it.archivedAt == null }, "Default sources must not be archived")
    }
}
