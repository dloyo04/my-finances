package com.myfinances.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class CurrencyDefinitionTest {

    // --- Lookup by code ---

    @Test
    fun `forCode USD returns correct definition`() {
        val def = CurrencyDefinition.forCode("USD")
        assertNotNull(def)
        assertEquals("USD", def.code)
        assertEquals("$", def.symbol)
        assertEquals(2, def.decimalPlaces)
        assertEquals("US Dollar", def.displayName)
    }

    @Test
    fun `forCode VES returns correct definition`() {
        val def = CurrencyDefinition.forCode("VES")
        assertNotNull(def)
        assertEquals("VES", def.code)
        assertEquals(2, def.decimalPlaces)
    }

    @Test
    fun `forCode EUR returns correct definition`() {
        val def = CurrencyDefinition.forCode("EUR")
        assertNotNull(def)
        assertEquals("EUR", def.code)
        assertEquals("€", def.symbol)
    }

    @Test
    fun `forCode ARS is rejected now that the catalog no longer carries it`() {
        assertFailsWith<IllegalArgumentException> {
            CurrencyDefinition.forCode("ARS")
        }
    }

    @Test
    fun `forCode BRL returns correct definition`() {
        val def = CurrencyDefinition.forCode("BRL")
        assertNotNull(def)
        assertEquals("BRL", def.code)
    }

    @Test
    fun `forCode GBP returns correct definition`() {
        val def = CurrencyDefinition.forCode("GBP")
        assertNotNull(def)
        assertEquals("GBP", def.code)
        assertEquals("£", def.symbol)
    }

    @Test
    fun `forCode USDT returns correct definition`() {
        val def = CurrencyDefinition.forCode("USDT")
        assertNotNull(def)
        assertEquals("USDT", def.code)
        assertEquals("₮", def.symbol)
        assertEquals(2, def.decimalPlaces)
        assertEquals("Tether USD", def.displayName)
    }

    // --- Catalog invariants ---

    @Test
    fun `every catalog currency has a distinct display symbol`() {
        val sharedSymbols = CurrencyDefinition.all
            .groupBy { it.symbol }
            .filterValues { it.size > 1 }
            .mapValues { (_, definitions) -> definitions.map { it.code } }

        assertTrue(
            sharedSymbols.isEmpty(),
            "Two currencies drawn with the same symbol cannot be told apart on screen: $sharedSymbols",
        )
    }

    @Test
    fun `forCode unknown throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            CurrencyDefinition.forCode("XYZ")
        }
    }

    @Test
    fun `forCode empty string throws IllegalArgumentException`() {
        assertFailsWith<IllegalArgumentException> {
            CurrencyDefinition.forCode("")
        }
    }

    @Test
    fun `isValid returns true for supported codes and false for others`() {
        assertTrue(CurrencyDefinition.isValid("USD"))
        assertTrue(CurrencyDefinition.isValid("VES"))
        assertFalse(CurrencyDefinition.isValid("XYZ"))
        assertFalse(CurrencyDefinition.isValid(""))
    }

    @Test
    fun `CurrencyDefinition constructor throws for negative decimalPlaces`() {
        assertFailsWith<IllegalArgumentException> {
            CurrencyDefinition("CAD", "$", -1, "Canadian Dollar")
        }
    }

    // --- BaseCurrencyConfig ---

    @Test
    fun `default base currency is USD`() {
        val config = BaseCurrencyConfig()
        assertEquals(CurrencyCode("USD"), config.baseCurrency)
    }

    @Test
    fun `base currency can be changed`() {
        val config = BaseCurrencyConfig()
        config.baseCurrency = CurrencyCode("EUR")
        assertEquals(CurrencyCode("EUR"), config.baseCurrency)
    }

    @Test
    fun `default base currency resolves to valid CurrencyDefinition`() {
        val config = BaseCurrencyConfig()
        val def = CurrencyDefinition.forCode(config.baseCurrency.value)
        assertEquals("USD", def.code)
    }

    @Test
    fun `baseCurrencyFlow emits updates when base currency is changed`() {
        val config = BaseCurrencyConfig()
        assertEquals(CurrencyCode("USD"), config.baseCurrencyFlow.value)
        config.baseCurrency = CurrencyCode("VES")
        assertEquals(CurrencyCode("VES"), config.baseCurrencyFlow.value)
    }
}
