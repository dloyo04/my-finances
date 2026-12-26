package com.nomoney.ui.loading

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nomoney.designsystem.NoMoneyTheme
import kotlin.math.min

/** Three pixel rows read as progress without another large control. */
private val matrixProgressHeight = 18.dp

@Composable
fun MatrixProgress(progress: Float, label: String, modifier: Modifier = Modifier) {
    val colors = NoMoneyTheme.colors
    val actual = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    Canvas(modifier.fillMaxWidth().height(matrixProgressHeight).semantics {
        contentDescription = label
        progressBarRangeInfo = ProgressBarRangeInfo(actual, 0f..1f)
    }) {
        val dx = size.width / matrixProgressColumns
        val dy = size.height / 3f
        val r = min(dx, dy) * .30f
        for (column in 0 until matrixProgressColumns) {
            val fraction = matrixProgressColumnFraction(actual, column)
            for (row in 0..2) drawCircle(lerp(colors.outlineStrong, colors.primary, fraction), r,
                Offset((column + .5f) * dx, (row + .5f) * dy))
        }
    }
}
