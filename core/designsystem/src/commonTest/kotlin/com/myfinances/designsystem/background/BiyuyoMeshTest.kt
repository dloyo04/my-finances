package com.myfinances.designsystem.background

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class BiyuyoMeshTest {

    @Test
    fun `farthest corner distance is the exact diagonal when the center sits at a corner`() {
        val distance = farthestCornerDistance(width = 100f, height = 100f, centerX = 0f, centerY = 0f)

        assertEquals(141.42136f, distance, absoluteTolerance = 0.01f)
    }

    @Test
    fun `the same fractional center yields a different absolute radius on a non-square canvas`() {
        val square = farthestCornerDistance(width = 200f, height = 200f, centerX = 100f, centerY = 100f)
        val wide = farthestCornerDistance(width = 400f, height = 100f, centerX = 200f, centerY = 50f)

        assertEquals(141.42136f, square, absoluteTolerance = 0.01f)
        assertEquals(206.15528f, wide, absoluteTolerance = 0.01f)
        assertNotEquals(square, wide)
    }

    @Test
    fun `farthest corner distance is symmetric under a horizontal reflection of the center`() {
        val original = farthestCornerDistance(width = 150f, height = 80f, centerX = 40f, centerY = 20f)
        val reflected = farthestCornerDistance(width = 150f, height = 80f, centerX = 150f - 40f, centerY = 20f)

        assertEquals(original, reflected, absoluteTolerance = 0.001f)
    }

    @Test
    fun `mesh stops match the verified radial-gradient table exactly`() {
        val stops = biyuyoMeshStops(darkTheme = false)
        assertEquals(3, stops.size)

        val green = stops[0]
        assertEquals(0.12f, green.centerX, absoluteTolerance = 0.001f)
        assertEquals(0.06f, green.centerY, absoluteTolerance = 0.001f)
        assertEquals(0.42f, green.radiusFraction, absoluteTolerance = 0.001f)
        assertEquals(0.24f, green.color.alpha, absoluteTolerance = 0.004f)
        assertEquals(meshGreen.red, green.color.red, absoluteTolerance = 0.004f)

        val periwinkle = stops[1]
        assertEquals(0.92f, periwinkle.centerX, absoluteTolerance = 0.001f)
        assertEquals(0.10f, periwinkle.centerY, absoluteTolerance = 0.001f)
        assertEquals(0.42f, periwinkle.radiusFraction, absoluteTolerance = 0.001f)
        assertEquals(0.20f, periwinkle.color.alpha, absoluteTolerance = 0.004f)

        val depth = stops[2]
        assertEquals(0.55f, depth.centerX, absoluteTolerance = 0.001f)
        assertEquals(0.88f, depth.centerY, absoluteTolerance = 0.001f)
        assertEquals(0.48f, depth.radiusFraction, absoluteTolerance = 0.001f)
        assertEquals(0.12f, depth.color.alpha, absoluteTolerance = 0.004f)
        assertEquals(meshDepth.red, depth.color.red, absoluteTolerance = 0.004f)
    }

    @Test
    fun `every dark stop is lighter than its light counterpart`() {
        // The stops composite at fixed low alphas, so a stop only registers if
        // it contrasts with the background under it. The previous single trio
        // put a near-black third stop on a near-black canvas — measured colour
        // distance 2.9, i.e. the screen painted three blobs and drew two.
        // Guarding the DIRECTION keeps a future retune from collapsing it again.
        val light = biyuyoMeshStops(darkTheme = false)
        val dark = biyuyoMeshStops(darkTheme = true)

        for (index in light.indices) {
            val lightLuma = light[index].color.let { it.red + it.green + it.blue }
            val darkLuma = dark[index].color.let { it.red + it.green + it.blue }
            assertTrue(darkLuma > lightLuma, "dark stop $index must out-lighten the light one")
        }
    }

    @Test
    fun `the end color of every stop shares its RGB and drops to zero alpha and is never Color Transparent`() {
        (biyuyoMeshStops(darkTheme = false) + biyuyoMeshStops(darkTheme = true)).forEach { stop ->
            val end = stop.endColor

            assertEquals(stop.color.red, end.red, absoluteTolerance = 0.004f)
            assertEquals(stop.color.green, end.green, absoluteTolerance = 0.004f)
            assertEquals(stop.color.blue, end.blue, absoluteTolerance = 0.004f)
            assertEquals(0f, end.alpha)
            assertNotEquals(Color.Transparent, end)
        }
    }
}
