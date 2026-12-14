package com.myfinances.android.widget

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.glance.appwidget.updateAll
import androidx.glance.color.ColorProvider
import com.myfinances.android.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.ceil

/**
 * Nothing OS day/night color tokens for Jetpack Glance widgets, mirroring
 * `:core:designsystem`'s monochrome gray + Signal Red contract (never `#FFFFFF`).
 */
internal object NothingWidgetColors {
    val surface = ColorProvider(day = Color(0xFFF7F7F5), night = Color(0xFF141517))
    val surfaceVariant = ColorProvider(day = Color(0xFFE6E6E2), night = Color(0xFF202225))
    val surface3 = ColorProvider(day = Color(0xFFD6D6D1), night = Color(0xFF2C2E33))
    val ink = ColorProvider(day = Color(0xFF2B2D32), night = Color(0xFFD8DAE0))
    val inkMuted = ColorProvider(day = Color(0xFF555860), night = Color(0xFF9497A0))
    val red = ColorProvider(day = Color(0xFFC8151D), night = Color(0xFFC8151D))
    val onRed = ColorProvider(day = Color(0xFFECECEA), night = Color(0xFFE8E8E6))
    val income = ColorProvider(day = Color(0xFF157A3D), night = Color(0xFF42D978))
}

internal enum class DotTextTone {
    PRIMARY,
    MUTED,
    RED,
    INCOME,
}

private const val DOT_DISPLAY_ASSET_PATH =
    "composeResources/com.myfinances.designsystem.generated.resources/font/dot_display_400.ttf"

@Volatile
private var cachedDotTypeface: Typeface? = null

private fun loadDotTypeface(context: Context): Typeface {
    cachedDotTypeface?.let { return it }
    val loaded = runCatching {
        Typeface.createFromAsset(context.applicationContext.assets, DOT_DISPLAY_ASSET_PATH)
    }.getOrDefault(Typeface.MONOSPACE)
    cachedDotTypeface = loaded
    return loaded
}

/**
 * Renders text using the packaged Nothing dot-matrix font (`Ndot57` locally /
 * `DotGothic16` in Git builds) into a density-matched bitmap, because Android
 * RemoteViews cannot bind custom font assets directly on `Text`.
 */
internal fun renderDotTitleBitmap(
    context: Context,
    text: String,
    textSizeSp: Float = 15f,
    tone: DotTextTone = DotTextTone.PRIMARY,
    colorOverrideArgb: Int? = null,
): Bitmap {
    val safeText = text.ifEmpty { " " }
    val metrics = context.resources.displayMetrics
    val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val inkColor = colorOverrideArgb ?: when (tone) {
        DotTextTone.PRIMARY -> if (isNight) 0xFFD8DAE0.toInt() else 0xFF2B2D32.toInt()
        DotTextTone.MUTED -> if (isNight) 0xFF9497A0.toInt() else 0xFF555860.toInt()
        DotTextTone.RED -> 0xFFC8151D.toInt()
        DotTextTone.INCOME -> if (isNight) 0xFF42D978.toInt() else 0xFF157A3D.toInt()
    }

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = loadDotTypeface(context)
        textSize = textSizeSp * metrics.density
        color = inkColor
        letterSpacing = 0.05f
    }
    val fontMetrics = paint.fontMetrics
    val textWidth = ceil(paint.measureText(safeText)).toInt().coerceAtLeast(1)
    val textHeight = ceil(fontMetrics.descent - fontMetrics.ascent).toInt().coerceAtLeast(1)
    val padX = (2f * metrics.density).toInt()
    val padY = (1f * metrics.density).toInt()

    val bitmap = Bitmap.createBitmap(
        textWidth + padX * 2,
        textHeight + padY * 2,
        Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(bitmap)
    canvas.drawText(safeText, padX.toFloat(), padY - fontMetrics.ascent, paint)
    return bitmap
}

internal fun targetLaunchIntent(
    context: Context,
    target: String? = null,
): Intent = Intent(context, MainActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    if (target != null) {
        putExtra(MainActivity.EXTRA_LAUNCH_TARGET, target)
    }
}

object BiyuyoWidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAllAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { QuickEntryWidget().updateAll(appContext) }
            runCatching { ConverterWidget().updateAll(appContext) }
        }
    }
}
