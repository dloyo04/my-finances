package com.nomoney.ingestion.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class StatementCsvTest {
    @Test fun `quoted descriptions dates and signed decimal amounts survive import`() {
        val rows = StatementCsv.parse("date,description,amount,currency,reference\n2026-12-01,\"Café, Avila\",-12.50,USD,a1\n2026-12-02,Nomina,40,USD,a2")
        assertTrue(rows.errors.isEmpty())
        assertEquals(2, rows.rows.size)
        assertEquals("Café, Avila", rows.rows[0].description)
        assertEquals("12.50", rows.rows[0].amount)
        assertEquals(MovementKind.EXPENSE, rows.rows[0].kind)
        assertEquals(MovementKind.INCOME, rows.rows[1].kind)
    }
    @Test fun `ambiguous amounts or invalid dates are rejected rather than coerced`() {
        val rows = StatementCsv.parse("date,description,amount,currency\n2026-99-01,Cafe,-12,USD\n2026-12-02,Cafe,12.000000000,USD")
        assertEquals(0, rows.rows.size)
        assertEquals(2, rows.errors.size)
    }
    @Test fun `identical rows without references remain distinct`() {
        val rows = StatementCsv.parse("date,description,amount,currency\n2026-12-01,Cafe,-12,USD\n2026-12-01,Cafe,-12,USD")
        assertEquals(listOf(2, 3), rows.rows.map { it.rowNumber })
    }
    @Test fun `an invalid header fails clearly`() {
        assertFailsWith<IllegalArgumentException> { StatementCsv.parse("foo,bar\na,b") }
    }
}
