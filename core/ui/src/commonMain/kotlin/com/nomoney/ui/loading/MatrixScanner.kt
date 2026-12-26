package com.nomoney.ui.loading

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import kotlin.math.min

/** The optical grid has an eleven-column document with a two-dot overhang. */
private val scannerSize = 120.dp

@Composable
fun MatrixScanner(label: String, modifier: Modifier = Modifier) {
    val colors = NoMoneyTheme.colors
    val phase = rememberInfiniteTransition(label = "document scan").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(NoMoneyTheme.motion.matrixScanPass, easing = LinearEasing), RepeatMode.Reverse),
        label = "scan row",
    )
    Column(
        modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NoMoneyTheme.spacing.sm),
    ) {
        Canvas(Modifier.size(scannerSize)) {
            val step = min(size.width / 15f, size.height / 11f)
            val p = phase.value
            for (row in 0..9) for (column in 0..10) if (scannerDocumentDot(column, row)) {
                drawCircle(lerp(colors.outlineStrong, colors.onSurface, scannerIntensity(p, row)),
                    step * .19f, Offset(center.x + (column - 5) * step, center.y + (row - 4.5f) * step))
            }
            for (column in -7..7) drawCircle(colors.primary, step * .235f,
                Offset(center.x + column * step, center.y + (scannerHeadRow(p) - 4.5f) * step))
        }
        BasicText(label, style = NoMoneyTheme.typography.monoLabel.copy(color = colors.onSurfaceVariant))
    }
}
