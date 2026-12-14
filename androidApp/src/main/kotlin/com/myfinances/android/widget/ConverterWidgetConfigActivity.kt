package com.myfinances.android.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myfinances.android.preferences.AppPreferences
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.background.nothingDotMatrixBackground
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.surface.NothingSurfaceStyle
import com.myfinances.feature.settings.AppThemeMode
import com.myfinances.ui.color.onColorFor
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import kotlin.math.roundToInt

/** Calibrated dot-matrix pitch matching the Converter widget tile. */
private val configDotGridPitch = 12.dp

/** Calibrated dot-matrix dot radius matching the Converter widget tile. */
private val configDotGridRadius = 0.75.dp

/** Subtle dot-matrix alpha on the control panel and live preview card. */
private const val CONFIG_DOT_GRID_ALPHA = 0.14f

/** Calibrated pitch for dotted horizontal hairlines. */
private val configDividerPitch = 6.dp

/** Calibrated dot radius for dotted horizontal hairlines. */
private val configDividerRadius = 0.7.dp

/** Opacity for dotted horizontal dividers inside the config sheet. */
private const val CONFIG_DIVIDER_ALPHA = 0.42f

/** Calibrated square size for the subtle preview backdrop so widget translucency reads clearly. */
private val previewCheckerSize = 14.dp

/** Subtle alpha for the tonal checkerboard behind the widget preview stage. */
private const val PREVIEW_CHECKER_ALPHA = 0.08f

/** Header red status dot matching the widget indicator. */
private val configHeaderDotSize = 6.dp

/** Swatch disc diameter for the 6 Nothing background presets. */
private val swatchDiscSize = 30.dp

/** Subtle ring width framing dark/light swatches against the panel surface. */
private val swatchRingWidth = 1.dp

/** Active indicator dot beneath the chosen swatch. */
private val swatchActiveDotSize = 4.dp

/** Height of the interactive Nothing dot-track opacity slider. */
private val sliderTouchHeight = 32.dp

/** Signal Red tactile slider thumb diameter. */
private val sliderThumbRadius = 7.dp

/** Circular Signal Red confirm disc matching the widget & amount pop-up. */
private val configConfirmDiscSize = 44.dp

/**
 * Nothing OS appearance configurator for [ConverterWidget].
 * Supports both Android launcher reconfiguration (`reconfigurable|configuration_optional`)
 * and direct launch from [ConverterAmountDialogActivity]. Lets the user customize
 * background color preset and opacity (`15%..100%`, default `82%`) with a live preview
 * floating directly over the user's real wallpaper.
 */
class ConverterWidgetConfigActivity : ComponentActivity() {

    private val appPreferences: AppPreferences by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)

        setContent {
            val themeMode by appPreferences.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }

            BiyuyoTheme(darkTheme = darkTheme, surfaceStyle = NothingSurfaceStyle) {
                val colors = BiyuyoTheme.colors
                val spacing = BiyuyoTheme.spacing
                val typography = BiyuyoTheme.typography
                val scope = rememberCoroutineScope()

                var selectedPreset by remember { mutableStateOf(WidgetBgPreset.AUTO) }
                var opacityPercent by remember { mutableIntStateOf(DEFAULT_WIDGET_OPACITY_PERCENT) }

                LaunchedEffect(appWidgetId) {
                    val (loadedPreset, loadedOpacity) = ConverterWidget.readAppearance(
                        context = applicationContext,
                        appWidgetId = appWidgetId,
                    )
                    selectedPreset = loadedPreset
                    opacityPercent = loadedOpacity
                }

                val panelDotColor = colors.onSurface.copy(alpha = CONFIG_DOT_GRID_ALPHA)
                val dividerDotColor = colors.onSurfaceVariant.copy(alpha = CONFIG_DIVIDER_ALPHA)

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
                        // Calm preview stage with subtle tonal grid so opacity changes read cleanly
                        val checkerTint = colors.onSurface.copy(alpha = PREVIEW_CHECKER_ALPHA)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BiyuyoTheme.shapes.card)
                                .background(colors.surfaceVariant, BiyuyoTheme.shapes.card)
                                .drawBehind {
                                    val cell = previewCheckerSize.toPx().coerceAtLeast(1f)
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
                            ConverterLivePreviewCard(
                                preset = selectedPreset,
                                opacityPercent = opacityPercent,
                                systemDark = systemDark,
                            )
                        }

                        // Nothing OS dot-matrix control panel
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(BiyuyoTheme.shapes.card)
                                .background(colors.surface, BiyuyoTheme.shapes.card)
                                .drawBehind {
                                    val pitchPx = configDotGridPitch.toPx().coerceAtLeast(1f)
                                    val radiusPx = configDotGridRadius.toPx()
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
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(configHeaderDotSize)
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
                                    text = "WIDGET",
                                    style = typography.monoLabel.copy(
                                        fontSize = 10.sp,
                                        color = colors.onSurfaceVariant,
                                    ),
                                )
                            }

                            ConfigDottedDivider(color = dividerDotColor)

                            // Background color preset swatches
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
                                                    onClick = { selectedPreset = preset },
                                                ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                                        ) {
                                            SwatchCircle(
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
                                                        .size(swatchActiveDotSize)
                                                        .clip(CircleShape)
                                                        .background(colors.primary),
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.size(swatchActiveDotSize))
                                            }
                                        }
                                    }
                                }
                            }

                            ConfigDottedDivider(color = dividerDotColor)

                            // Opacity dot-track slider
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
                                NothingDotOpacitySlider(
                                    valuePercent = opacityPercent,
                                    activeColor = colors.onSurface,
                                    inactiveColor = colors.onSurface3.copy(alpha = 0.45f),
                                    thumbColor = colors.primary,
                                    onValueChange = { opacityPercent = it },
                                )
                            }

                            ConfigDottedDivider(color = dividerDotColor)

                            // Footer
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
                                            onClick = { finish() },
                                        )
                                        .padding(vertical = spacing.sm, horizontal = spacing.xs),
                                )

                                val confirmInk = onColorFor(colors.primary)
                                Box(
                                    modifier = Modifier
                                        .size(configConfirmDiscSize)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                        .clickable {
                                            scope.launch {
                                                ConverterWidget.applyAppearance(
                                                    context = applicationContext,
                                                    appWidgetId = appWidgetId,
                                                    preset = selectedPreset,
                                                    opacityPercent = opacityPercent,
                                                )
                                                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                                    val resultIntent = Intent().putExtra(
                                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                                        appWidgetId,
                                                    )
                                                    setResult(RESULT_OK, resultIntent)
                                                } else {
                                                    setResult(RESULT_OK)
                                                }
                                                finish()
                                            }
                                        },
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
        }
    }
}

@Composable
private fun ConverterLivePreviewCard(
    preset: WidgetBgPreset,
    opacityPercent: Int,
    systemDark: Boolean,
) {
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val alpha = opacityPercent.coerceIn(MIN_WIDGET_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT) / 100f
    val effectiveDark = preset.fixedDark ?: systemDark
    val bgColor = preset.previewColor(systemDark).copy(alpha = alpha)

    val ink = when {
        preset.isAccentRed -> onColorFor(colors.primary)
        effectiveDark -> darkBiyuyoColors.onSurface
        else -> lightBiyuyoColors.onSurface
    }
    val inkMuted = when {
        preset.isAccentRed -> onColorFor(colors.primary).copy(alpha = 0.75f)
        effectiveDark -> darkBiyuyoColors.onSurfaceVariant
        else -> lightBiyuyoColors.onSurfaceVariant
    }
    val dotOverlayColor = ink.copy(alpha = CONFIG_DOT_GRID_ALPHA)
    val dividerColor = inkMuted.copy(alpha = CONFIG_DIVIDER_ALPHA)
    val accentDiscBg = if (preset.isAccentRed) darkBiyuyoColors.surface else colors.primary
    val accentDiscInk = onColorFor(colors.primary)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BiyuyoTheme.shapes.card)
            .background(bgColor, BiyuyoTheme.shapes.card)
            .drawBehind {
                val pitchPx = configDotGridPitch.toPx().coerceAtLeast(1f)
                val radiusPx = configDotGridRadius.toPx()
                val start = pitchPx / 2f
                var y = start
                while (y < size.height) {
                    var x = start
                    while (x < size.width) {
                        drawCircle(
                            color = dotOverlayColor,
                            radius = radiusPx,
                            center = Offset(x, y),
                        )
                        x += pitchPx
                    }
                    y += pitchPx
                }
            }
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(configHeaderDotSize)
                    .clip(CircleShape)
                    .background(accentDiscBg),
            )
            Spacer(modifier = Modifier.width(spacing.xs))
            BasicText(
                text = "CONVERSOR",
                style = typography.display.copy(fontSize = 13.sp, color = ink),
            )
            Spacer(modifier = Modifier.weight(1f))
            BasicText(
                text = "VISTA PREVIA",
                style = typography.monoLabel.copy(fontSize = 8.5.sp, color = inkMuted),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BasicText(
                    text = "USD / BCV",
                    style = typography.monoLabel.copy(fontSize = 9.sp, color = inkMuted),
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                BasicText(
                    text = "$ 1",
                    style = typography.display.copy(fontSize = 30.sp, color = ink),
                )
            }

            Column(
                modifier = Modifier.width(30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(accentDiscBg),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "⇄",
                        style = typography.monoLabel.copy(fontSize = 12.sp, color = accentDiscInk),
                    )
                }
            }

            Spacer(modifier = Modifier.width(spacing.sm))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                PreviewOutputRow(code = "VES", value = "Bs. 939.32", ink = ink, muted = inkMuted)
                ConfigDottedDivider(color = dividerColor)
                PreviewOutputRow(code = "USDT", value = "₮ 0.86", ink = ink, muted = inkMuted)
                ConfigDottedDivider(color = dividerColor)
                PreviewOutputRow(code = "EUR", value = "€ 0.93", ink = ink, muted = inkMuted)
            }
        }
    }
}

@Composable
private fun PreviewOutputRow(
    code: String,
    value: String,
    ink: Color,
    muted: Color,
) {
    val typography = BiyuyoTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = code,
            style = typography.monoLabel.copy(fontSize = 8.5.sp, color = muted),
        )
        Spacer(modifier = Modifier.weight(1f))
        BasicText(
            text = value,
            style = typography.monoLabel.copy(fontSize = 10.5.sp, color = ink),
        )
    }
}

@Composable
private fun SwatchCircle(
    preset: WidgetBgPreset,
    ringColor: Color,
) {
    Canvas(
        modifier = Modifier
            .size(swatchDiscSize)
            .clip(CircleShape)
            .border(width = swatchRingWidth, color = ringColor, shape = CircleShape),
    ) {
        if (preset == WidgetBgPreset.AUTO) {
            // Split circle communicating automatic Day/Night Nothing surface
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
private fun NothingDotOpacitySlider(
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
            .height(sliderTouchHeight)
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
        val pad = sliderThumbRadius.toPx()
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
            radius = sliderThumbRadius.toPx(),
            center = Offset(thumbX, cy),
        )
    }
}

@Composable
private fun ConfigDottedDivider(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val pitchPx = configDividerPitch.toPx().coerceAtLeast(1f)
        val radiusPx = configDividerRadius.toPx()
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
