package com.nomoney.exchange.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VesQuoteTableTest {
    @Test
    fun `conversion preserves same currency and uses both quotes without inventing a missing rate`() {
        val table = VesQuoteTable(BigDecimal.fromInt(40), BigDecimal.fromInt(50))
        val mode = DecimalMode(decimalPrecision = 12, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
        val amount = BigDecimal.fromInt(5)
        assertEquals(amount, table.convert(amount, "USDT", "USDT", mode))
        assertEquals(BigDecimal.fromInt(4), table.convert(amount, "USD", "EUR", mode))
        assertNull(table.convert(amount, "USD", "USDT", mode))
    }

    @Test
    fun `only VES has an implicit quote and missing or nonpositive quotes are unavailable`() {
        val table = VesQuoteTable(BigDecimal.fromInt(40), BigDecimal.ZERO, BigDecimal.fromInt(-1))
        assertEquals(BigDecimal.ONE, table.vesPerUnit("VES"))
        assertEquals(BigDecimal.fromInt(40), table.vesPerUnit("USD"))
        for (code in listOf("EUR", "USDT", "XYZ")) assertNull(table.vesPerUnit(code))
        assertNull(VesQuoteTable().vesPerUnit("USD"))
    }
}
