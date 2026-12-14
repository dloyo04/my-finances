package com.myfinances.android.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.myfinances.categorization.domain.CategoryKind

internal val QE_LAST_CATEGORY_ID_KEY = stringPreferencesKey("qe_v2_last_category_id")
internal val QE_LAST_SUMMARY_KEY = stringPreferencesKey("qe_v3_last_summary")
internal val QE_LAST_WAS_INCOME_KEY = stringPreferencesKey("qe_v2_last_was_income")

/**
 * Compact 2×2 Nothing OS Hardware Tile for Quick Entry:
 * - Translucent dot-matrix Nothing surface, configurable 6 colors + opacity (default 82%).
 * - Header: red dot + Ndot57 `REGISTRO`.
 * - Center: Large tactile Signal Red circular `+` hardware disc.
 * - Bottom: Compact telemetry caption (last saved summary or `+ NUEVO`).
 * - Tapping anywhere launches [QuickEntryDialogActivity] with the built-in calculator
 *   keypad, Expense/Income/Transfer modes, full Account picker, and searchable Category picker.
 */
class QuickEntryWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = currentState<Preferences>()
            val appearance = resolveWidgetAppearance(context, prefs)
            val lastSummary = prefs[QE_LAST_SUMMARY_KEY].orEmpty()
            val lastWasIncome = prefs[QE_LAST_WAS_INCOME_KEY] == "INCOME"

            val titleBitmap = renderDotTitleBitmap(
                context = context,
                text = "REGISTRO",
                textSizeSp = 11.5f,
                colorOverrideArgb = appearance.dotTitleColorArgb,
            )

            val launchIntent = Intent(context, QuickEntryDialogActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
                putExtra(QuickEntryDialogActivity.EXTRA_BG_PRESET_ID, appearance.preset.id)
                putExtra(QuickEntryDialogActivity.EXTRA_OPACITY_PERCENT, appearance.opacityPercent)
            }

            QuickEntryCompactTileContent(
                appearance = appearance,
                titleBitmap = titleBitmap,
                statusCaption = lastSummary.ifBlank { "+ NUEVO" },
                highlightIncome = lastSummary.isNotBlank() && lastWasIncome && !appearance.preset.isAccentRed,
                launchIntent = launchIntent,
            )
        }
    }

    companion object {
        internal suspend fun readAppearance(
            context: Context,
            appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
        ): Pair<WidgetBgPreset, Int> = runCatching {
            val manager = GlanceAppWidgetManager(context)
            val targetId = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrNull()
            } else {
                manager.getGlanceIds(QuickEntryWidget::class.java).firstOrNull()
            } ?: return@runCatching WidgetBgPreset.AUTO to DEFAULT_WIDGET_OPACITY_PERCENT
            val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, targetId)
            val preset = WidgetBgPreset.fromId(prefs[WIDGET_BG_PRESET_KEY])
            val opacity = (prefs[WIDGET_OPACITY_KEY] ?: DEFAULT_WIDGET_OPACITY_PERCENT)
                .coerceIn(MIN_WIDGET_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT)
            preset to opacity
        }.getOrDefault(WidgetBgPreset.AUTO to DEFAULT_WIDGET_OPACITY_PERCENT)

        internal suspend fun applyAppearance(
            context: Context,
            appWidgetId: Int,
            preset: WidgetBgPreset,
            opacityPercent: Int,
        ) {
            val manager = GlanceAppWidgetManager(context)
            val clamped = opacityPercent.coerceIn(MIN_WIDGET_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT)
            val targetIds = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                listOfNotNull(runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrNull())
            } else {
                manager.getGlanceIds(QuickEntryWidget::class.java)
            }
            for (glanceId in targetIds) {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[WIDGET_BG_PRESET_KEY] = preset.id
                        this[WIDGET_OPACITY_KEY] = clamped
                    }
                }
                QuickEntryWidget().update(context, glanceId)
            }
        }

        suspend fun recordSavedEntryAcrossWidgets(
            context: Context,
            isIncome: Boolean,
            summaryText: String,
            categoryId: String? = null,
        ) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(QuickEntryWidget::class.java)
            for (glanceId in ids) {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        if (!categoryId.isNullOrBlank()) {
                            this[QE_LAST_CATEGORY_ID_KEY] = categoryId
                        }
                        this[QE_LAST_SUMMARY_KEY] = summaryText
                        this[QE_LAST_WAS_INCOME_KEY] = if (isIncome) "INCOME" else "EXPENSE"
                    }
                }
                QuickEntryWidget().update(context, glanceId)
            }
            BiyuyoWidgetUpdater.updateAllAsync(context)
        }

        suspend fun selectCategoryAcrossWidgets(context: Context, categoryId: String, kind: CategoryKind) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(QuickEntryWidget::class.java)
            for (glanceId in ids) {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[QE_LAST_CATEGORY_ID_KEY] = categoryId
                        this[QE_LAST_WAS_INCOME_KEY] = if (kind == CategoryKind.INCOME) "INCOME" else "EXPENSE"
                    }
                }
                QuickEntryWidget().update(context, glanceId)
            }
        }
    }
}

@Composable
private fun QuickEntryCompactTileContent(
    appearance: ResolvedWidgetAppearance,
    titleBitmap: Bitmap,
    statusCaption: String,
    highlightIncome: Boolean,
    launchIntent: Intent,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(appearance.bgColorProvider)
            .cornerRadius(28.dp)
            .clickable(actionStartActivity(launchIntent)),
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(appearance.dotOverlayRes))
                .cornerRadius(28.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Minimal Header: red indicator dot + Ndot57 REGISTRO
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(5.dp)
                        .background(appearance.headerDotColorProvider)
                        .cornerRadius(99.dp),
                ) {}
                Spacer(modifier = GlanceModifier.width(5.dp))
                Image(
                    provider = ImageProvider(titleBitmap),
                    contentDescription = "REGISTRO",
                    modifier = GlanceModifier.height(13.dp),
                )
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            // Iconic Nothing OS Signal Red circular `+` hardware disc
            Image(
                provider = ImageProvider(appearance.plusDiscRes),
                contentDescription = "Nuevo registro",
                modifier = GlanceModifier.size(50.dp),
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            // Subtle telemetry footer
            Text(
                text = statusCaption,
                maxLines = 1,
                style = TextStyle(
                    color = if (highlightIncome) NothingWidgetColors.income else appearance.inkMutedColorProvider,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }
}

class QuickEntryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickEntryWidget()
}
