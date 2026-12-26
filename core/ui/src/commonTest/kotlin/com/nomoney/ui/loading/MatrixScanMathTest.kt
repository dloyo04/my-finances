package com.nomoney.ui.loading

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class MatrixScanMathTest {
    @Test fun `scanner head covers the complete document`() {
        assertEquals(0f, scannerHeadRow(0f)); assertEquals(4.5f, scannerHeadRow(.5f))
        assertEquals(9f, scannerHeadRow(1f)); assertEquals(9f, scannerHeadRow(2f))
    }
    @Test fun `scanner lights the head more strongly than a distant row`() {
        assertTrue(scannerIntensity(0f, 0) > scannerIntensity(0f, 9))
        assertTrue(scannerIntensity(1f, 9) > scannerIntensity(1f, 0))
    }
    @Test fun `document has outline and three text rows`() {
        assertTrue(scannerDocumentDot(0, 5)); assertTrue(scannerDocumentDot(10, 5))
        assertTrue(scannerDocumentDot(5, 0)); assertTrue(scannerDocumentDot(5, 9))
        for (row in listOf(2, 4, 6)) assertTrue(scannerDocumentDot(5, row))
        assertFalse(scannerDocumentDot(5, 3)); assertFalse(scannerDocumentDot(-1, 2))
    }
    @Test fun `pixel progress starts empty ends full and clamps`() {
        for (col in 0 until matrixProgressColumns) {
            assertEquals(0f, matrixProgressColumnFraction(-.2f, col))
            assertEquals(1f, matrixProgressColumnFraction(1.2f, col))
            assertEquals(0f, matrixProgressColumnFraction(Float.NaN, col))
        }
    }
    @Test fun `actual bytes fill proportional complete and partial columns`() {
        val cells = (0 until matrixProgressColumns).map { matrixProgressColumnFraction(.5f, it) }
        assertEquals(12.5f, cells.sum())
        assertEquals(1f, cells[11]); assertEquals(.5f, cells[12]); assertEquals(0f, cells[13])
        assertTrue(cells.zipWithNext().all { it.first >= it.second })
    }
}
