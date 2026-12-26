package com.nomoney.android.startup

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.loading.MatrixLoading

@Composable
internal fun StartupLoading(active: Boolean, modifier: Modifier = Modifier) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    var revealed by rememberSaveable { mutableStateOf(false) }
    val reveal = remember { Animatable(if (revealed) 1f else 0f) }
    LaunchedEffect(active) {
        if (active && !revealed) {
            reveal.animateTo(1f, tween(motion.brandReveal, easing = LinearEasing))
            revealed = true
        }
    }
    Column(
        modifier = modifier.fillMaxSize().systemBarsPadding().padding(spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Spacer(Modifier.weight(.9f))
        Canvas(Modifier.size(startupMarkSize)) {
            val phase = reveal.value
            val scale = size.minDimension / 55f
            startupLogoDots.forEach { dot ->
                val start = if (dot.accent) .30f + ((dot.y - 33f) / 42f).coerceIn(0f, 1f) * .24f
                    else ((dot.y - 28f) / 52f).coerceIn(0f, 1f) * .32f
                val lit = ((phase - start) / .13f).coerceIn(0f, 1f)
                if (lit > 0f) drawCircle(
                    color = if (dot.accent) colors.primary else colors.onSurface,
                    radius = dot.radius * scale * lit,
                    center = Offset(center.x + (dot.x - 54f) * scale, center.y + (dot.y - 54f) * scale),
                    alpha = lit,
                )
            }
        }
        BasicText(
            "NO MONEY",
            modifier = Modifier.drawWithContent {
                val shown = reveal.value.coerceIn(0f, 1f)
                clipRect(right = size.width * shown) { this@drawWithContent.drawContent() }
            },
            style = typography.display.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.weight(1.7f))
        MatrixLoading("Preparando tus datos", active = active)
    }
}

/** Launcher mark without the adaptive icon's safe-zone padding. */
private val startupMarkSize = 124.dp
