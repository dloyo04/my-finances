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
)

val biyuyoMotion = BiyuyoMotion()
