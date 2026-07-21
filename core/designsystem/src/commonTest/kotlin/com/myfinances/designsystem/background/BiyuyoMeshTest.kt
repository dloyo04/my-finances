package com.myfinances.designsystem.background

import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.backdropBlue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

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
        assertEquals(3, biyuyoMeshStops.size)

        val green = biyuyoMeshStops[0]
        assertEquals(0.12f, green.centerX, absoluteTolerance = 0.001f)
        assertEquals(0.06f, green.centerY, absoluteTolerance = 0.001f)
        assertEquals(0.42f, green.radiusFraction, absoluteTolerance = 0.001f)
        assertEquals(0.24f, green.color.alpha, absoluteTolerance = 0.004f)
        assertEquals(meshGreen.red, green.color.red, absoluteTolerance = 0.004f)

        val blue = biyuyoMeshStops[1]
        assertEquals(0.92f, blue.centerX, absoluteTolerance = 0.001f)
        assertEquals(0.10f, blue.centerY, absoluteTolerance = 0.001f)
        assertEquals(0.42f, blue.radiusFraction, absoluteTolerance = 0.001f)
        assertEquals(0.20f, blue.color.alpha, absoluteTolerance = 0.004f)

        val coral = biyuyoMeshStops[2]
        assertEquals(0.55f, coral.centerX, absoluteTolerance = 0.001f)
        assertEquals(0.88f, coral.centerY, absoluteTolerance = 0.001f)
        assertEquals(0.48f, coral.radiusFraction, absoluteTolerance = 0.001f)
        assertEquals(0.12f, coral.color.alpha, absoluteTolerance = 0.004f)
        assertEquals(meshCoral.red, coral.color.red, absoluteTolerance = 0.004f)
    }

    @Test
    fun `the blue stop reuses backdropBlue rather than a new constant`() {
        val blue = biyuyoMeshStops[1]

        assertEquals(backdropBlue.red, blue.color.red, absoluteTolerance = 0.004f)
        assertEquals(backdropBlue.green, blue.color.green, absoluteTolerance = 0.004f)
        assertEquals(backdropBlue.blue, blue.color.blue, absoluteTolerance = 0.004f)
    }

    @Test
    fun `the end color of every stop shares its RGB and drops to zero alpha and is never Color Transparent`() {
        biyuyoMeshStops.forEach { stop ->
            val end = stop.endColor

            assertEquals(stop.color.red, end.red, absoluteTolerance = 0.004f)
            assertEquals(stop.color.green, end.green, absoluteTolerance = 0.004f)
            assertEquals(stop.color.blue, end.blue, absoluteTolerance = 0.004f)
            assertEquals(0f, end.alpha)
            assertNotEquals(Color.Transparent, end)
        }
    }
}
