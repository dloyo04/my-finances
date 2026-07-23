package com.myfinances.uiglass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported
import com.myfinances.designsystem.surface.SurfaceStyle

/**
 * Selects among three pre-built [SurfaceStyle] tiers by two independent
 * capability booleans. Pure and total: no platform capability probe, no
 * Compose runtime, no `backdrop` type in its signature — every branch is
 * reachable and pinned by `kotlin.test` with sentinel tiers.
 *
 * There is deliberately no tier for "runtime shader supported but render
 * effect is not" — that combination has never been observed on a real
 * device and would require an inverted tier nobody has designed; it
 * degrades to [fallback] exactly like the "neither supported" case.
 */
internal fun selectGlassTier(
    renderEffectSupported: Boolean,
    runtimeShaderSupported: Boolean,
    full: SurfaceStyle,
    basic: SurfaceStyle,
    fallback: SurfaceStyle,
): SurfaceStyle = when {
    renderEffectSupported && runtimeShaderSupported -> full
    renderEffectSupported -> basic
    else -> fallback
}

/**
 * The real capability-probed factory: reads the two platform capability
 * probes once per composition and resolves the tier via [selectGlassTier].
 *
 * `basic` is a placeholder for slice 2c ([GlassBasicSurfaceStyle] does not
 * exist yet) — it deliberately falls back to [fallback] rather than a fake
 * tier, so a device that only supports `RenderEffect` (no runtime shader)
 * gets the honest degraded-but-correct tier instead of a style nobody has
 * built or reviewed yet. Replace this `basic = fallback` argument with the
 * real [GlassBasicSurfaceStyle] instance in 2c.
 */
@Composable
internal fun glassSurfaceStyle(backdrop: Backdrop, fallback: SurfaceStyle): SurfaceStyle {
    val renderEffectSupported = isRenderEffectSupported()
    val runtimeShaderSupported = isRuntimeShaderSupported()
    val full = remember(backdrop) { GlassSurfaceStyle(backdrop) }

    return selectGlassTier(
        renderEffectSupported = renderEffectSupported,
        runtimeShaderSupported = runtimeShaderSupported,
        full = full,
        basic = fallback,
        fallback = fallback,
    )
}
