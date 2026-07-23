package com.myfinances.uiglass

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported
import com.kyant.backdrop.shadow.Shadow

/**
 * Slice-2a spike proof, not production code: exists solely to verify
 * `io.github.kyant0:backdrop:2.0.0`'s real `commonMain` API compiles for
 * android + iosArm64 + iosSimulatorArm64 (verified by
 * `:core:ui-glass:compileAndroidMain`/`compileKotlinIosArm64`/
 * `compileKotlinIosSimulatorArm64`) before the real tiers depend on it. The
 * `rememberLayerBackdrop`/`Modifier.layerBackdrop` pair is separately proven
 * live, under Robolectric, in [BackdropRobolectricProbeTest].
 *
 * Findings (full verbatim signature list in the apply report): `Backdrop`,
 * `Modifier.drawBackdrop`, the effect builders (`blur`, `colorControls`,
 * `vibrancy`, `lens`), `Highlight`/`Shadow`, and the two capability probes
 * `isRenderEffectSupported()`/`isRuntimeShaderSupported()` all live in
 * `commonMain` under `com.kyant.backdrop` (not `.platform`, not
 * Android-only) — no androidMain/iosMain split was needed for the factory.
 */
@Composable
internal fun backdropApiCompileProof(backdrop: Backdrop): Modifier {
    val capabilitiesSupported = isRenderEffectSupported() && isRuntimeShaderSupported()

    return Modifier.drawBackdrop(
        backdrop = backdrop,
        shape = { RectangleShape },
        effects = {
            blur(radius = 20f)
            colorControls(brightness = 0f, contrast = 1f, saturation = if (capabilitiesSupported) 1.7f else 1f)
            vibrancy()
            lens(refractionHeight = 12f, refractionAmount = 24f)
        },
        highlight = { Highlight.Default },
        shadow = { Shadow.Default },
    )
}
