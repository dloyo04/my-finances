package com.myfinances.uiglass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.designsystem.surface.SurfaceStyle
import kotlin.test.Test
import kotlin.test.assertSame

/**
 * [selectGlassTier] is a pure, total function over the two capability
 * booleans — no Robolectric, no composition needed to exercise it. Each
 * [Sentinel] instance is a distinct object so [assertSame] pins the exact
 * branch taken, not merely structural equality.
 */
class GlassTierSelectionTest {
    private class Sentinel : SurfaceStyle {
        @Composable
        override fun surfaceModifier(shape: Shape, role: SurfaceRole, tint: Color?): Modifier = Modifier
    }

    private val full = Sentinel()
    private val basic = Sentinel()
    private val fallback = Sentinel()

    @Test
    fun `both capabilities supported selects the full tier`() {
        val result = selectGlassTier(
            renderEffectSupported = true,
            runtimeShaderSupported = true,
            full = full,
            basic = basic,
            fallback = fallback,
        )

        assertSame(full, result)
    }

    @Test
    fun `render effect only selects the basic tier`() {
        val result = selectGlassTier(
            renderEffectSupported = true,
            runtimeShaderSupported = false,
            full = full,
            basic = basic,
            fallback = fallback,
        )

        assertSame(basic, result)
    }

    @Test
    fun `neither capability supported selects the fallback tier`() {
        val result = selectGlassTier(
            renderEffectSupported = false,
            runtimeShaderSupported = false,
            full = full,
            basic = basic,
            fallback = fallback,
        )

        assertSame(fallback, result)
    }

    @Test
    fun `runtime shader only without render effect selects the fallback tier and never an inverted tier`() {
        val result = selectGlassTier(
            renderEffectSupported = false,
            runtimeShaderSupported = true,
            full = full,
            basic = basic,
            fallback = fallback,
        )

        assertSame(fallback, result)
    }
}
