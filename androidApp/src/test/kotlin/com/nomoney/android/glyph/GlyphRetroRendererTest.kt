package com.nomoney.android.glyph

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphRetroRendererTest {
    @Test
    fun `all eleven states have valid full size native frames and loop`() {
        assertEquals(11, GlyphVisualState.entries.size)
        for (state in GlyphVisualState.entries) {
            val first = GlyphMatrixShaderRenderer.renderFrame(state, 0f)
            assertEquals(625, first.size)
            assertTrue(first.any { it > 0 })
            assertTrue(first.all { it in 0..4095 })
            assertArrayEquals(first, GlyphMatrixShaderRenderer.renderFrame(state, GlyphMatrixShaderRenderer.durationMs(state) / 1000f))
        }
    }

    @Test
    fun `native mask expands precisely the 489 documented leds`() {
        val positions = GlyphMatrixShaderRenderer.activeLedPositions()
        assertEquals(489, positions.size)
        assertEquals(listOf(7,11,15,17,19,21,21,23,23,25,25,25,25,25,25,25,23,23,21,21,19,17,15,11,7),
            (0..24).map { y -> positions.count { it / 25 == y } })
        val frame = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.IDLE, 0f)
        assertTrue(frame.indices.filterNot { it in positions }.all { frame[it] == 0 })
    }

    @Test
    fun `mint shows a narrow edge during one quarter turn`() {
        val front = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.IDLE, 0f)
        val edge = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.IDLE, GlyphMatrixShaderRenderer.durationMs(GlyphVisualState.IDLE) / 4000f)
        fun width(frame: IntArray): Int = frame.indices.filter { frame[it] > 0 }.map { it % 25 }.distinct().size
        assertTrue(width(front) > 15)
        assertTrue(width(edge) <= 5)
    }

    @Test
    fun `voice indicator reflects real microphone rms without changing the cassette reels`() {
        val quiet = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.VOICE_RECORDING, 0.5f, voiceRms = 0f)
        val loud = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.VOICE_RECORDING, 0.5f, voiceRms = 1f)
        val strip = (15..19).map { 8 * 25 + it }
        assertTrue(strip.all { loud[it] > quiet[it] })
        assertTrue(quiet.indices.filterNot { it in strip }.all { quiet[it] == loud[it] })
    }

    @Test
    fun `the budget needle changes only with actual consumption`() {
        val low = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.NOTIF_BUDGET, 0f, budgetPercent = 20)
        val later = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.NOTIF_BUDGET, 1.1f, budgetPercent = 20)
        val high = GlyphMatrixShaderRenderer.renderFrame(GlyphVisualState.NOTIF_BUDGET, 0f, budgetPercent = 95)
        assertArrayEquals(low, later)
        assertFalse(low.contentEquals(high))
    }

    @Test
    fun `always on display stays static and dim`() {
        val state = GlyphVisualState.IDLE
        val active = GlyphMatrixShaderRenderer.renderFrame(state, 0f)
        val aod = GlyphMatrixShaderRenderer.renderFrame(state, 1f, aod = true)
        assertArrayEquals(aod, GlyphMatrixShaderRenderer.renderFrame(state, 3f, aod = true))
        assertTrue(aod.max() < active.max())
    }
}
