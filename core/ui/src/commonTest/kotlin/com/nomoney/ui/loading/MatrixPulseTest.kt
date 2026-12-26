package com.nomoney.ui.loading

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MatrixPulseTest {
    @Test fun `wave wraps without a visible jump`() {
        for (row in -4..4) for (column in -4..4) {
            assertEquals(matrixPulseIntensity(0f, row, column), matrixPulseIntensity(1f, row, column), 0.00001f)
        }
    }
    @Test fun `pulse spreads from center toward the edge`() {
        val center = matrixPulseIntensity(.57f, 0, 0)
        assertTrue(center > matrixPulseIntensity(.57f, 0, 4))
        assertTrue(matrixPulseIntensity(.05f, 0, 4) > matrixPulseIntensity(.05f, 0, 0))
    }
    @Test fun `all matrix cells remain within the brightness range`() {
        for (frame in 0..20) for (row in -4..4) for (column in -4..4) {
            assertTrue(matrixPulseIntensity(frame / 20f, row, column) in 0f..1f)
        }
    }
}
