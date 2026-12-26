package com.nomoney.designsystem.motion

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * The motion scale. `quick` and `standard` are not calibrated in the abstract —
 * they are the two durations already in production before this token existed:
 * `OnboardingScreen`'s currency-dropdown flourish (180ms) and its step
 * transition (260ms). `press` is `NoMoneyButton`'s under-damped spring, the
 * only spring in the kit. Naming what already shipped, not inventing new feel.
 *
 * `enter`/`exit` are Compose's own built-in curves, not new math: entrances
 * arrive fast then settle ([LinearOutSlowInEasing]), exits build momentum
 * before leaving ([FastOutLinearInEasing]). A symmetric easing on both
 * directions of the same transition is the anti-pattern this pair replaces.
 */
data class NoMoneyMotion(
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

    /**
     * The blinking caret of an amount being typed: alpha pulses out and back in
     * for as long as the field is on screen.
     *
     * This is the one motion nobody triggers and nobody can dismiss — a caret is
     * how a keypad-driven amount says "I am waiting for the next digit", so it
     * runs without a user action and still belongs in the scale rather than at
     * the call site. A reversing tween rather than a hard on/off step so the
     * blink reads as a soft pulse next to a large figure, and linear because
     * there is no direction of travel for an ease to favour. 530ms per half
     * cycle sits at the platform text-caret cadence of roughly one blink a
     * second.
     */
    val caretBlink: InfiniteRepeatableSpec<Float> = infiniteRepeatable(
        animation = tween(durationMillis = 530, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
    ),
    /** A calm indeterminate CPU, OCR or startup pulse. */
    val matrixPulseCycle: Int = 1220,
    /** One-shot startup brand reveal; never delays completion of real startup. */
    val brandReveal: Int = 1500,
    /** A document scanning pass, reversed smoothly instead of jumping back. */
    val matrixScanPass: Int = 2400,
)

val nomoneyMotion = NoMoneyMotion()
