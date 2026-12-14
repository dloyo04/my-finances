package com.myfinances.android.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import com.myfinances.android.R
import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.ui.color.onColorFor

internal val WIDGET_BG_PRESET_KEY = stringPreferencesKey("nothing_widget_bg_preset")
internal val WIDGET_OPACITY_KEY = intPreferencesKey("nothing_widget_opacity_pct")

/** Slightly translucent by default so the wallpaper breathes subtly behind the dot-matrix canvas. */
internal const val DEFAULT_WIDGET_OPACITY_PERCENT = 82
internal const val MIN_WIDGET_OPACITY_PERCENT = 15
internal const val MAX_WIDGET_OPACITY_PERCENT = 100

/** Minimum opacity floor for widget pop-ups so text stays crisp even when the widget is very transparent. */
internal const val MIN_DIALOG_OPACITY_PERCENT = 85

internal fun resolveDialogSurfaceAlpha(widgetOpacityPercent: Int): Float =
    widgetOpacityPercent.coerceIn(MIN_DIALOG_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT) / 100f

/**
 * Curated Nothing OS background presets for configurable widgets.
 * `AUTO` tracks the system day/night surface (`#141517` / `#F7F7F5`) as default.
 */
internal enum class WidgetBgPreset(
    val id: String,
    val label: String,
    val dayColor: Color,
    val nightColor: Color,
    val fixedDark: Boolean? = null,
    val isAccentRed: Boolean = false,
) {
    AUTO(
        id = "auto",
        label = "Auto",
        dayColor = Color(0xFFF7F7F5),
        nightColor = Color(0xFF141517),
        fixedDark = null,
    ),
    OLED(
        id = "oled",
        label = "Negro",
        dayColor = Color(0xFF000000),
        nightColor = Color(0xFF000000),
        fixedDark = true,
    ),
    GRAPHITE(
        id = "graphite",
        label = "Grafito",
        dayColor = Color(0xFF141517),
        nightColor = Color(0xFF141517),
        fixedDark = true,
    ),
    STONE(
        id = "stone",
        label = "Piedra",
        dayColor = Color(0xFF26282C),
        nightColor = Color(0xFF26282C),
        fixedDark = true,
    ),
    PAPER(
        id = "paper",
        label = "Papel",
        dayColor = Color(0xFFF7F7F5),
        nightColor = Color(0xFFF7F7F5),
        fixedDark = false,
    ),
    SIGNAL_RED(
        id = "red",
        label = "Rojo",
        dayColor = Color(0xFFC8151D),
        nightColor = Color(0xFFC8151D),
        fixedDark = true,
        isAccentRed = true,
    ),
    ;

    fun previewColor(systemDark: Boolean): Color = if (systemDark) nightColor else dayColor

    companion object {
        fun fromId(id: String?): WidgetBgPreset =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

internal data class ResolvedWidgetAppearance(
    val preset: WidgetBgPreset,
    val opacityPercent: Int,
    val effectiveDark: Boolean,
    val bgColorProvider: GlanceColorProvider,
    val inkColorProvider: GlanceColorProvider,
    val inkMutedColorProvider: GlanceColorProvider,
    val headerDotColorProvider: GlanceColorProvider,
    val dotOverlayRes: Int,
    val dividerHRes: Int,
    val dividerVRes: Int,
    val swapDiscRes: Int,
    val plusDiscRes: Int,
    val dotTitleColorArgb: Int,
)

internal fun resolveWidgetAppearance(
    context: Context,
    prefs: Preferences,
): ResolvedWidgetAppearance {
    val preset = WidgetBgPreset.fromId(prefs[WIDGET_BG_PRESET_KEY])
    val opacityPercent = (prefs[WIDGET_OPACITY_KEY] ?: DEFAULT_WIDGET_OPACITY_PERCENT)
        .coerceIn(MIN_WIDGET_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT)
    val alpha = opacityPercent / 100f
    val systemNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val effectiveDark = preset.fixedDark ?: systemNight

    val bgProvider = ColorProvider(
        day = preset.dayColor.copy(alpha = alpha),
        night = preset.nightColor.copy(alpha = alpha),
    )

    val spec = when {
        preset.isAccentRed -> AppearanceInkSpec(
            ink = ColorProvider(day = Color(0xFFECECEA), night = Color(0xFFECECEA)),
            muted = ColorProvider(day = Color(0xFFD8C2C3), night = Color(0xFFD8C2C3)),
            headerDot = ColorProvider(day = Color(0xFF141517), night = Color(0xFF141517)),
            titleArgb = 0xFFECECEA.toInt(),
            swapDiscRes = R.drawable.ic_nothing_swap_disc_dark,
            plusDiscRes = R.drawable.ic_nothing_plus_disc_dark,
        )

        preset == WidgetBgPreset.AUTO -> AppearanceInkSpec(
            ink = NothingWidgetColors.ink,
            muted = NothingWidgetColors.inkMuted,
            headerDot = NothingWidgetColors.red,
            titleArgb = if (effectiveDark) 0xFFD8DAE0.toInt() else 0xFF2B2D32.toInt(),
            swapDiscRes = R.drawable.ic_nothing_swap_disc,
            plusDiscRes = R.drawable.ic_nothing_plus_disc,
        )

        effectiveDark -> AppearanceInkSpec(
            ink = ColorProvider(day = Color(0xFFD8DAE0), night = Color(0xFFD8DAE0)),
            muted = ColorProvider(day = Color(0xFF9497A0), night = Color(0xFF9497A0)),
            headerDot = NothingWidgetColors.red,
            titleArgb = 0xFFD8DAE0.toInt(),
            swapDiscRes = R.drawable.ic_nothing_swap_disc,
            plusDiscRes = R.drawable.ic_nothing_plus_disc,
        )

        else -> AppearanceInkSpec(
            ink = ColorProvider(day = Color(0xFF2B2D32), night = Color(0xFF2B2D32)),
            muted = ColorProvider(day = Color(0xFF555860), night = Color(0xFF555860)),
            headerDot = NothingWidgetColors.red,
            titleArgb = 0xFF2B2D32.toInt(),
            swapDiscRes = R.drawable.ic_nothing_swap_disc,
            plusDiscRes = R.drawable.ic_nothing_plus_disc,
        )
    }

    return ResolvedWidgetAppearance(
        preset = preset,
        opacityPercent = opacityPercent,
        effectiveDark = effectiveDark,
        bgColorProvider = bgProvider,
        inkColorProvider = spec.ink,
        inkMutedColorProvider = spec.muted,
        headerDotColorProvider = spec.headerDot,
        dotOverlayRes = if (effectiveDark) R.drawable.overlay_nothing_dot_light else R.drawable.overlay_nothing_dot_dark,
        dividerHRes = if (effectiveDark) R.drawable.divider_nothing_dots_h_light else R.drawable.divider_nothing_dots_h_dark,
        dividerVRes = if (effectiveDark) R.drawable.divider_nothing_dots_v_light else R.drawable.divider_nothing_dots_v_dark,
        swapDiscRes = spec.swapDiscRes,
        plusDiscRes = spec.plusDiscRes,
        dotTitleColorArgb = spec.titleArgb,
    )
}

private data class AppearanceInkSpec(
    val ink: GlanceColorProvider,
    val muted: GlanceColorProvider,
    val headerDot: GlanceColorProvider,
    val titleArgb: Int,
    val swapDiscRes: Int,
    val plusDiscRes: Int,
)

/**
 * Opaque palette for lightweight widget pop-ups so the pop-up surface always
 * matches the user's configured widget background color (without transparency).
 */
internal data class OpaqueWidgetDialogPalette(
    val surface: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val dotGrid: Color,
    val accent: Color,
    val onAccent: Color,
    val incomeInk: Color,
)

internal fun resolveOpaqueWidgetDialogPalette(
    preset: WidgetBgPreset,
    systemDark: Boolean,
    themeColors: BiyuyoColors,
    incomeColor: Color,
): OpaqueWidgetDialogPalette {
    val effectiveDark = preset.fixedDark ?: systemDark
    val surface = preset.previewColor(systemDark)
    val onPrimary = onColorFor(themeColors.primary)

    return when {
        preset.isAccentRed -> OpaqueWidgetDialogPalette(
            surface = surface,
            ink = onPrimary,
            inkMuted = onPrimary.copy(alpha = 0.78f),
            inkSubtle = onPrimary.copy(alpha = 0.48f),
            dotGrid = onPrimary.copy(alpha = 0.14f),
            accent = darkBiyuyoColors.surface,
            onAccent = onPrimary,
            incomeInk = onPrimary,
        )

        effectiveDark -> OpaqueWidgetDialogPalette(
            surface = surface,
            ink = darkBiyuyoColors.onSurface,
            inkMuted = darkBiyuyoColors.onSurfaceVariant,
            inkSubtle = darkBiyuyoColors.onSurface3,
            dotGrid = darkBiyuyoColors.onSurface.copy(alpha = 0.14f),
            accent = themeColors.primary,
            onAccent = onPrimary,
            incomeInk = incomeColor,
        )

        else -> OpaqueWidgetDialogPalette(
            surface = surface,
            ink = lightBiyuyoColors.onSurface,
            inkMuted = lightBiyuyoColors.onSurfaceVariant,
            inkSubtle = lightBiyuyoColors.onSurface3,
            dotGrid = lightBiyuyoColors.onSurface.copy(alpha = 0.14f),
            accent = themeColors.primary,
            onAccent = onPrimary,
            incomeInk = incomeColor,
        )
    }
}
