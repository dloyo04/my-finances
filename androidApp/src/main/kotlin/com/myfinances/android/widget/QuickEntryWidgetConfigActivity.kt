package com.myfinances.android.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myfinances.android.preferences.AppPreferences
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.surface.NothingSurfaceStyle
import com.myfinances.feature.settings.AppThemeMode
import com.myfinances.ui.color.onColorFor
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/** Calibrated square preview size echoing the compact 2×2 Quick Entry tile. */
private val compactPreviewTileSize = 148.dp

/** Iconic circular `+` hardware disc diameter inside the 2×2 preview tile. */
private val compactPreviewPlusDiscSize = 48.dp

/**
 * Nothing OS appearance configurator for the compact 2×2 [QuickEntryWidget].
 */
class QuickEntryWidgetConfigActivity : ComponentActivity() {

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
                val scope = rememberCoroutineScope()
                var selectedPreset by remember { mutableStateOf(WidgetBgPreset.AUTO) }
                var opacityPercent by remember { mutableIntStateOf(DEFAULT_WIDGET_OPACITY_PERCENT) }

                LaunchedEffect(appWidgetId) {
                    val (loadedPreset, loadedOpacity) = QuickEntryWidget.readAppearance(
                        context = applicationContext,
                        appWidgetId = appWidgetId,
                    )
                    selectedPreset = loadedPreset
                    opacityPercent = loadedOpacity
                }

                NothingWidgetAppearanceConfigScreen(
                    darkTheme = darkTheme,
                    widgetBadgeLabel = "REGISTRO",
                    selectedPreset = selectedPreset,
                    opacityPercent = opacityPercent,
                    onSelectPreset = { selectedPreset = it },
                    onOpacityChange = { opacityPercent = it },
                    onCancel = { finish() },
                    onConfirm = {
                        scope.launch {
                            QuickEntryWidget.applyAppearance(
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
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        QuickEntryCompactPreviewTile(
                            preset = selectedPreset,
                            opacityPercent = opacityPercent,
                            systemDark = systemDark,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickEntryCompactPreviewTile(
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
    val dotOverlayColor = ink.copy(alpha = SHARED_CONFIG_DOT_ALPHA)
    val accentDiscBg = if (preset.isAccentRed) darkBiyuyoColors.surface else colors.primary
    val accentDiscInk = onColorFor(colors.primary)

    Column(
        modifier = Modifier
            .size(compactPreviewTileSize)
            .clip(BiyuyoTheme.shapes.card)
            .background(bgColor, BiyuyoTheme.shapes.card)
            .drawBehind {
                val pitchPx = sharedConfigDotPitch.toPx().coerceAtLeast(1f)
                val radiusPx = sharedConfigDotRadius.toPx()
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
            .padding(spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(sharedConfigHeaderDotSize)
                    .clip(CircleShape)
                    .background(accentDiscBg),
            )
            Spacer(modifier = Modifier.width(spacing.xs))
            BasicText(
                text = "REGISTRO",
                style = typography.display.copy(fontSize = 11.5.sp, color = ink),
            )
        }

        Box(
            modifier = Modifier
                .size(compactPreviewPlusDiscSize)
                .clip(CircleShape)
                .background(accentDiscBg),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = "+",
                style = typography.display.copy(fontSize = 26.sp, color = accentDiscInk),
            )
        }

        BasicText(
            text = "− $ 12.50",
            style = typography.monoLabel.copy(fontSize = 9.sp, color = inkMuted),
        )
    }
}
