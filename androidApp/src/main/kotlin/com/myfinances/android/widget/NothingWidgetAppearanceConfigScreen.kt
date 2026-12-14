package com.myfinances.android.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.background.nothingDotMatrixBackground
import com.myfinances.ui.color.onColorFor
import kotlin.math.roundToInt

/** Calibrated dot-matrix pitch matching the Nothing OS widget tile. */
internal val sharedConfigDotPitch = 12.dp

/** Calibrated dot-matrix dot radius matching the Nothing OS widget tile. */
internal val sharedConfigDotRadius = 0.75.dp

/** Subtle dot-matrix alpha shared across widget config panels and previews. */
internal const val SHARED_CONFIG_DOT_ALPHA = 0.14f

/** Calibrated pitch for dotted horizontal hairlines. */
private val sharedDividerPitch = 6.dp

/** Calibrated dot radius for dotted horizontal hairlines. */
private val sharedDividerRadius = 0.7.dp

/** Opacity for dotted horizontal dividers inside config sheets. */
internal const val SHARED_CONFIG_DIVIDER_ALPHA = 0.42f

/** Calibrated square size for the calm preview stage checkerboard behind translucent previews. */
private val sharedPreviewCheckerSize = 14.dp

/** Subtle alpha for the tonal checkerboard behind the widget preview stage. */
private const val SHARED_PREVIEW_CHECKER_ALPHA = 0.08f

/** Header red status dot matching the widget indicator. */
internal val sharedConfigHeaderDotSize = 6.dp

/** Swatch disc diameter for the 6 Nothing background presets. */
private val sharedSwatchDiscSize = 30.dp

/** Subtle ring width framing swatches against the panel surface. */
private val sharedSwatchRingWidth = 1.dp

/** Active indicator dot beneath the chosen swatch. */
private val sharedSwatchActiveDotSize = 4.dp

/** Height of the interactive Nothing dot-track opacity slider. */
private val sharedSliderTouchHeight = 32.dp

/** Signal Red tactile slider thumb radius. */
private val sharedSliderThumbRadius = 7.dp

/** Circular Signal Red confirm disc matching all Nothing OS widget sheets. */
private val sharedConfirmDiscSize = 44.dp

/**
 * Shared full-screen Nothing OS appearance configurator reused across all
 * configurable widgets (Converter, Quick Entry, Privacy Balance).
 */
@Composable
internal fun NothingWidgetAppearanceConfigScreen(
    darkTheme: Boolean,
    widgetBadgeLabel: String,
    selectedPreset: WidgetBgPreset,
    opacityPercent: Int,
    onSelectPreset: (WidgetBgPreset) -> Unit,
    onOpacityChange: (Int) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    previewContent: @Composable () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val panelDotColor = colors.onSurface.copy(alpha = SHARED_CONFIG_DOT_ALPHA)
    val dividerDotColor = colors.onSurfaceVariant.copy(alpha = SHARED_CONFIG_DIVIDER_ALPHA)
    val checkerTint = colors.onSurface.copy(alpha = SHARED_PREVIEW_CHECKER_ALPHA)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nothingDotMatrixBackground(darkTheme = darkTheme)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // Calm preview stage so opacity changes read cleanly without launcher clutter
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BiyuyoTheme.shapes.card)
                    .background(colors.surfaceVariant, BiyuyoTheme.shapes.card)
                    .drawBehind {
                        val cell = sharedPreviewCheckerSize.toPx().coerceAtLeast(1f)
                        var row = 0
                        var y = 0f
                        while (y < size.height) {
                            var col = 0
                            var x = 0f
                            while (x < size.width) {
                                if ((row + col) % 2 == 0) {
                                    drawRect(
                                        color = checkerTint,
                                        topLeft = Offset(x, y),
                                        size = Size(cell, cell),
                                    )
                                }
                                x += cell
                                col++
                            }
                            y += cell
                            row++
                        }
                    }
                    .padding(spacing.lg),
            ) {
                previewContent()
            }

            // Nothing OS dot-matrix control panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BiyuyoTheme.shapes.card)
                    .background(colors.surface, BiyuyoTheme.shapes.card)
                    .drawBehind {
                        val pitchPx = sharedConfigDotPitch.toPx().coerceAtLeast(1f)
                        val radiusPx = sharedConfigDotRadius.toPx()
                        val start = pitchPx / 2f
                        var y = start
                        while (y < size.height) {
                            var x = start
                            while (x < size.width) {
                                drawCircle(
                                    color = panelDotColor,
                                    radius = radiusPx,
                                    center = Offset(x, y),
                                )
                                x += pitchPx
                            }
                            y += pitchPx
                        }
                    }
                    .padding(horizontal = spacing.xl, vertical = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(sharedConfigHeaderDotSize)
                            .clip(CircleShape)
                            .background(colors.primary),
                    )
                    Spacer(modifier = Modifier.width(spacing.xs))
                    BasicText(
                        text = "APARIENCIA",
                        style = typography.display.copy(
                            fontSize = 14.sp,
                            color = colors.onSurface,
                        ),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    BasicText(
                        text = widgetBadgeLabel,
                        style = typography.monoLabel.copy(
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant,
                        ),
                    )
                }

                SharedConfigDottedDivider(color = dividerDotColor)

                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    BasicText(
                        text = "FONDO",
                        style = typography.monoLabel.copy(
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        WidgetBgPreset.entries.forEach { preset ->
                            val isSelected = selectedPreset == preset
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { onSelectPreset(preset) },
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                SharedSwatchCircle(
                                    preset = preset,
                                    ringColor = if (isSelected) {
                                        colors.primary
                                    } else {
                                        colors.onSurface3.copy(alpha = 0.55f)
                                    },
                                )
                                BasicText(
                                    text = preset.label.uppercase(),
                                    style = typography.monoLabel.copy(
                                        fontSize = 8.5.sp,
                                        color = if (isSelected) colors.onSurface else colors.onSurface3,
                                    ),
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(sharedSwatchActiveDotSize)
                                            .clip(CircleShape)
                                            .background(colors.primary),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(sharedSwatchActiveDotSize))
                                }
                            }
                        }
                    }
                }

                SharedConfigDottedDivider(color = dividerDotColor)

                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = "OPACIDAD",
                            style = typography.monoLabel.copy(
                                fontSize = 10.sp,
                                color = colors.onSurfaceVariant,
                            ),
                        )
                        BasicText(
                            text = "$opacityPercent%",
                            style = typography.display.copy(
                                fontSize = 18.sp,
                                color = colors.onSurface,
                            ),
                        )
                    }
                    SharedNothingDotOpacitySlider(
                        valuePercent = opacityPercent,
                        activeColor = colors.onSurface,
                        inactiveColor = colors.onSurface3.copy(alpha = 0.45f),
                        thumbColor = colors.primary,
                        onValueChange = onOpacityChange,
                    )
                }

                SharedConfigDottedDivider(color = dividerDotColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "CANCELAR",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onCancel,
                            )
                            .padding(vertical = spacing.sm, horizontal = spacing.xs),
                    )

                    val confirmInk = onColorFor(colors.primary)
                    Box(
                        modifier = Modifier
                            .size(sharedConfirmDiscSize)
                            .clip(CircleShape)
                            .background(colors.primary)
                            .clickable(onClick = onConfirm),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val checkPath = Path().apply {
                                moveTo(size.width * 0.16f, size.height * 0.54f)
                                lineTo(size.width * 0.42f, size.height * 0.78f)
                                lineTo(size.width * 0.86f, size.height * 0.24f)
                            }
                            drawPath(
                                path = checkPath,
                                color = confirmInk,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SharedConfigDottedDivider(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val pitchPx = sharedDividerPitch.toPx().coerceAtLeast(1f)
        val radiusPx = sharedDividerRadius.toPx()
        val cy = size.height / 2f
        var x = pitchPx / 2f
        while (x < size.width) {
            drawCircle(
                color = color,
                radius = radiusPx,
                center = Offset(x, cy),
            )
            x += pitchPx
        }
    }
}

@Composable
private fun SharedSwatchCircle(
    preset: WidgetBgPreset,
    ringColor: Color,
) {
    Canvas(
        modifier = Modifier
            .size(sharedSwatchDiscSize)
            .clip(CircleShape)
            .border(width = sharedSwatchRingWidth, color = ringColor, shape = CircleShape),
    ) {
        if (preset == WidgetBgPreset.AUTO) {
            drawArc(
                color = preset.nightColor,
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = true,
                size = Size(size.width, size.height),
            )
            drawArc(
                color = preset.dayColor,
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = true,
                size = Size(size.width, size.height),
            )
        } else {
            drawCircle(color = preset.nightColor)
        }
    }
}

@Composable
private fun SharedNothingDotOpacitySlider(
    valuePercent: Int,
    activeColor: Color,
    inactiveColor: Color,
    thumbColor: Color,
    onValueChange: (Int) -> Unit,
) {
    val range = (MAX_WIDGET_OPACITY_PERCENT - MIN_WIDGET_OPACITY_PERCENT).toFloat()
    val fraction = ((valuePercent - MIN_WIDGET_OPACITY_PERCENT) / range).coerceIn(0f, 1f)

    fun mapOffsetToPercent(x: Float, width: Float): Int {
        if (width <= 0f) return valuePercent
        val f = (x / width).coerceIn(0f, 1f)
        val raw = MIN_WIDGET_OPACITY_PERCENT + f * range
        return ((raw / 5f).roundToInt() * 5).coerceIn(MIN_WIDGET_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(sharedSliderTouchHeight)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onValueChange(mapOffsetToPercent(offset.x, size.width.toFloat()))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onValueChange(mapOffsetToPercent(change.position.x, size.width.toFloat()))
                }
            },
    ) {
        val pad = sharedSliderThumbRadius.toPx()
        val usableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
        val cy = size.height / 2f
        val thumbX = pad + fraction * usableWidth

        val stepCount = 18
        for (i in 0..stepCount) {
            val dotX = pad + (i.toFloat() / stepCount) * usableWidth
            val isActive = dotX <= thumbX
            drawCircle(
                color = if (isActive) activeColor else inactiveColor,
                radius = if (isActive) 2.dp.toPx() else 1.4.dp.toPx(),
                center = Offset(dotX, cy),
            )
        }

        drawCircle(
            color = thumbColor,
            radius = sharedSliderThumbRadius.toPx(),
            center = Offset(thumbX, cy),
        )
    }
}
