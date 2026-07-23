package com.myfinances.uiglass

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.drawPlainBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Slice-2a Robolectric boundary spike, not a production golden. Two findings,
 * both recorded here (see the apply report for the full writeup):
 *
 * 1. [isRenderEffectSupported] and [isRuntimeShaderSupported] both report
 *    `true` under Robolectric's `NATIVE` graphics mode at SDK 34 — they read
 *    `Build.VERSION.SDK_INT`, not an actual GPU/driver probe, so Robolectric
 *    satisfies the same API-level check a real device would. This does NOT
 *    mean glass renders identically to a real device.
 * 2. [drawBackdrop]'s *default* highlight/shadow both build a `RuntimeShader`
 *    (`HighlightStyle.Default`'s SkSL) that Robolectric's native shader
 *    runtime rejects at draw time with `'color' is not a valid layout
 *    qualifier` (`RuntimeShaderNatives.nativeCreateBuilder`) — a REAL crash,
 *    not a silent no-op. [drawPlainBackdrop] (effects only: no highlight, no
 *    shadow) draws without crashing and captures a real screenshot.
 *
 * Conclusion for 2b/2c: goldens are Branch A (presence-only) for anything
 * that reaches [drawBackdrop]'s shader-based highlight/shadow — those crash
 * this host, not merely render blank — and can only be Branch B (real pixel
 * comparison) for the effects-only [drawPlainBackdrop] path. On-device manual
 * proof remains the accepted evidence for the full tier's highlight/shadow.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BackdropRobolectricProbeTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `capabilities read supported and the effects-only backdrop draws without crashing`() {
        var renderEffectSupported = false
        var runtimeShaderSupported = false

        composeTestRule.setContent {
            renderEffectSupported = isRenderEffectSupported()
            runtimeShaderSupported = isRuntimeShaderSupported()

            val backdrop = rememberLayerBackdrop()
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .layerBackdrop(backdrop)
                    .background(Color.Blue),
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .drawPlainBackdrop(
                        backdrop = backdrop,
                        shape = { RectangleShape },
                        effects = { blur(radius = 8f) },
                    ),
            )
        }

        // Finding 1: Robolectric's capability probes are API-level checks,
        // not real hardware probes — both report supported at SDK 34.
        check(renderEffectSupported && runtimeShaderSupported) {
            "Robolectric capability support changed at SDK 34 - re-evaluate the goldens Branch A/B decision for core/ui-glass"
        }

        // Finding 2: the effects-only path (no highlight/shadow shader)
        // captures without crashing.
        composeTestRule.onRoot().captureRoboImage()
    }
}
