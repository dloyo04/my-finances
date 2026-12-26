package com.nomoney.ui.loading

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import com.nomoney.designsystem.NoMoneyTheme

/** Reveal only after a genuine load; already available data and filters do not restart it. */
@Composable
fun rememberMatrixArrival(loading: Boolean): Modifier {
    val motion = NoMoneyTheme.motion
    val arrival = remember { Animatable(if (loading) 0f else 1f) }
    LaunchedEffect(loading) {
        if (loading) arrival.snapTo(0f)
        else arrival.animateTo(1f, tween(motion.standard, easing = motion.enter))
    }
    return Modifier.drawWithContent {
        val progress = arrival.value
        if (progress >= 1f) drawContent() else {
            val bands = 5
            val bandHeight = size.height / bands
            val mask = Path()
            for (band in 0 until bands) {
                val width = ((progress * 1.35f - .35f * band / (bands - 1)).coerceIn(0f, 1f)) * size.width
                if (width > 0f) mask.addRect(Rect(0f, band * bandHeight, width, (band + 1) * bandHeight))
            }
            clipPath(mask) { this@drawWithContent.drawContent() }
        }
    }
}
