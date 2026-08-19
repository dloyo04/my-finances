package com.myfinances.designsystem.motion

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring

/**
 * The motion scale. `quick` and `standard` are not calibrated in the abstract —
 * they are the two durations already in production before this token existed:
 * `OnboardingScreen`'s currency-dropdown flourish (180ms) and its step
 * transition (260ms). `press` is `BiyuyoButton`'s under-damped spring, the
 * only spring in the kit. Naming what already shipped, not inventing new feel.
 *
 * `enter`/`exit` are Compose's own built-in curves, not new math: entrances
 * arrive fast then settle ([LinearOutSlowInEasing]), exits build momentum
 * before leaving ([FastOutLinearInEasing]). A symmetric easing on both
 * directions of the same transition is the anti-pattern this pair replaces.
 */
data class BiyuyoMotion(
    val quick: Int = 180,
    val standard: Int = 260,
    val enter: Easing = LinearOutSlowInEasing,
    val exit: Easing = FastOutLinearInEasing,
    val press: AnimationSpec<Float> = spring(dampingRatio = 0.5f, stiffness = 300f),

    /**
     * How small a modal starts before it scales into place.
     *
     * A modal has no travel axis to slide along — it is already where it is
     * going — so the scale IS its entrance. 0.92 rather than something smaller
     * because a dialog that grows visibly reads as a popup toy; this is just
     * enough to register as arriving.
     *
     * A token because two modals now share it. It was a private constant in
     * each of them, which is the "two copies of one number" the design rules
     * name, and it matters that they stay equal: two overlays arriving at
     * different scales on the same screen read as a bug rather than a style.
     */
    val modalEnterScale: Float = 0.92f,
)

val biyuyoMotion = BiyuyoMotion()
