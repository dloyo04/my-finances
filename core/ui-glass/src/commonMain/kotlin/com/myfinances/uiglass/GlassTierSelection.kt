package com.myfinances.uiglass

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
