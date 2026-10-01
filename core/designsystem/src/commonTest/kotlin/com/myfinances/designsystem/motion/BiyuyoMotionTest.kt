package com.myfinances.designsystem.motion

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import kotlin.test.Test
import kotlin.test.assertEquals

class BiyuyoMotionTest {
    @Test
    fun `duration tokens match the values already shipped in OnboardingScreen`() {
        assertEquals(180, biyuyoMotion.quick)
        assertEquals(260, biyuyoMotion.standard)
    }

    @Test
    fun `entrances ease out and exits ease in — never the same curve both ways`() {
        assertEquals(LinearOutSlowInEasing, biyuyoMotion.enter)
        assertEquals(FastOutLinearInEasing, biyuyoMotion.exit)
    }

    @Test
    fun `caret blink fades out and back in on a half second pulse`() {
        val blink = biyuyoMotion.caretBlink
        val pulse = blink.animation as TweenSpec<Float>

        assertEquals(RepeatMode.Reverse, blink.repeatMode)
        assertEquals(530, pulse.durationMillis)
        assertEquals(LinearEasing, pulse.easing)
    }

    @Test
    fun `press spring matches BiyuyoButton's under-damped feel`() {
        val spring = biyuyoMotion.press as SpringSpec<Float>
        assertEquals(0.5f, spring.dampingRatio)
        assertEquals(300f, spring.stiffness)
    }
}
