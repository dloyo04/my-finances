package com.nomoney.ui.button

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DotFlowGeometryTest {
    @Test
    fun `normal and held contour samples double density without changing order`() {
        for (count in 1..199) {
            val resting = (0 until count).map { dotFlowFraction(it, count, 0f, false) }
            val held = (0 until count).flatMap { listOf(dotFlowFraction(it, count, 1f, false), dotFlowFraction(it, count, 1f, true)) }
            assertEquals(count, resting.size)
            assertEquals(count * 2, held.size)
            for (i in resting.indices) assertEquals(i.toFloat() / count, resting[i], 0.0001f)
            for (i in held.indices) {
                val next = if (i == held.lastIndex) held.first() + 1f else held[i + 1]
                assertEquals(1f / (count * 2), next - held[i], 0.0001f)
            }
        }
    }

    @Test
    fun `new dots emerge from existing ones and travel continuously into gaps`() {
        val count = 20
        val index = 4
        val rest = dotFlowFraction(index, count, 0f, false)
        assertEquals(rest, dotFlowFraction(index, count, 0f, true))
        val old = dotFlowFraction(index, count, 0.5f, false)
        val inserted = dotFlowFraction(index, count, 0.5f, true)
        assertTrue(old > rest)
        assertTrue(inserted > old)
        assertEquals(0.25f / count, inserted - old, 0.0001f)
        assertEquals(0f, dotFlowInsertedAlpha(0f))
        assertEquals(0.5f, dotFlowInsertedAlpha(0.5f), 0.0001f)
        assertEquals(1f, dotFlowInsertedAlpha(1f))
        assertEquals(rest, dotFlowFraction(index, count, -0.2f, true))
        assertEquals(1f, dotFlowInsertedAlpha(1.2f))
    }
}
