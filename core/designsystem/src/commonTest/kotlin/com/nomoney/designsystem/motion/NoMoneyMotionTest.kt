package com.nomoney.designsystem.motion

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import kotlin.test.Test
import kotlin.test.assertEquals

class NoMoneyMotionTest {
    @Test
    fun `duration tokens match the values already shipped in OnboardingScreen`() {
        assertEquals(180, nomoneyMotion.quick)
        assertEquals(260, nomoneyMotion.standard)
    }

    @Test
    fun `entrances ease out and exits ease in — never the same curve both ways`() {
        assertEquals(LinearOutSlowInEasing, nomoneyMotion.enter)
        assertEquals(FastOutLinearInEasing, nomoneyMotion.exit)
    }

    @Test
    fun `caret blink fades out and back in on a half second pulse`() {
        val blink = nomoneyMotion.caretBlink
        val pulse = blink.animation as TweenSpec<Float>

        assertEquals(RepeatMode.Reverse, blink.repeatMode)
        assertEquals(530, pulse.durationMillis)
        assertEquals(LinearEasing, pulse.easing)
    }

    @Test
    fun `press spring matches NoMoneyButton's under-damped feel`() {
        val spring = nomoneyMotion.press as SpringSpec<Float>
        assertEquals(0.5f, spring.dampingRatio)
        assertEquals(300f, spring.stiffness)
    }
}
