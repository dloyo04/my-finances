package com.nomoney.ui.loading

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import kotlin.math.cos
import kotlin.math.sin

/** The approved compact nine-cell matrix is an optical calibration. */
private val matrixLoaderSize = 80.dp

@Composable
private fun matrixPhase(active: Boolean): State<Float> {
    val motion = NoMoneyTheme.motion
    return if (active) rememberInfiniteTransition(label = "matrix loading").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(motion.matrixPulseCycle, easing = LinearEasing), RepeatMode.Restart),
        label = "matrix wave",
    ) else rememberUpdatedState(.57f)
}

@Composable
fun MatrixPulse(modifier: Modifier = Modifier, active: Boolean = true) {
    val colors = NoMoneyTheme.colors
    val phase = matrixPhase(active)
    Canvas(modifier) {
        val step = size.minDimension / 9f
        val current = phase.value
        for (row in -4..4) for (column in -4..4) {
            val intensity = matrixPulseIntensity(current, row, column)
            val ink = lerp(colors.onSurface3.copy(alpha = .22f), colors.onSurface, intensity)
            val color = if ((row == 0 || column == 0) && intensity > .76f)
                lerp(ink, colors.primary, (intensity - .76f) / .24f) else ink
            drawCircle(color, radius = step * (.17f + intensity * .07f),
                center = Offset(center.x + column * step, center.y + row * step))
        }
    }
}

/** Quiet orbit reserved for refreshing data which remains visible. */
@Composable
fun MatrixOrbit(modifier: Modifier = Modifier) {
    val colors = NoMoneyTheme.colors
    val phase = matrixPhase(true)
    Canvas(modifier) {
        val r = size.minDimension * .38f
        val dotRadius = size.minDimension * .055f
        for (index in 0 until 12) {
            val position = index / 12f
            val distance = (phase.value - position + 1f) % 1f
            val intensity = (1f - distance * 2f).coerceIn(0f, 1f)
            val angle = position * 2f * kotlin.math.PI.toFloat()
            drawCircle(lerp(colors.outlineStrong, colors.primary, intensity), dotRadius,
                Offset(center.x + cos(angle) * r, center.y + sin(angle) * r))
        }
    }
}

@Composable
fun MatrixLoading(label: String, modifier: Modifier = Modifier, active: Boolean = true) {
    val spacing = NoMoneyTheme.spacing
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            modifier = Modifier.semantics(mergeDescendants = true) {
                if (active) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
        ) {
            MatrixPulse(Modifier.size(matrixLoaderSize), active)
            BasicText(label, style = NoMoneyTheme.typography.caption.copy(
                color = NoMoneyTheme.colors.onSurfaceVariant, textAlign = TextAlign.Center))
        }
    }
}
