package com.nomoney.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Coin
import com.adamglin.phosphoricons.regular.Fingerprint
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.dimension.NoMoneyOpacity
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.money.CurrencyDefinition
import com.nomoney.ui.badge.StatusBadge
import com.nomoney.ui.card.GroupedCard
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.detail.DetailRow
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.form.FormSectionLabel
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.mascot.NoMoneyEmote
import com.nomoney.ui.mascot.NoMoneyMascot
import com.nomoney.ui.modal.NoMoneyBottomSheet

enum class AppThemeMode { SYSTEM, DARK, LIGHT }

@Immutable
data class WidgetPresetItem(
    val title: String,
    val amount: String,
    val currency: String,
    val category: String,
)

/**
 * The settings screen.
 *
 * Deliberately NOT a second copy of the "Más" menu. The reference file is
 * titled "Más" and repeats the same nine management destinations the bottom
 * sheet already offers; this screen keeps only what exists nowhere else — the
 * base currency, the security row, and which version is installed. Two menus
 * with the same contents is a redundancy, not a feature.
 *
 * Dumb: a pure function of [state], with no ViewModel lookup inside it. The
 * container half is [SettingsRoute].
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeSelected: (AppThemeMode) -> Unit = {},
    onBaseCurrencySelected: (String) -> Unit = {},
    widgetPresets: List<WidgetPresetItem> = emptyList(),
    onWidgetPresetSaved: (index: Int, preset: WidgetPresetItem) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing
    var editingPresetIndex by remember { mutableStateOf<Int?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                BasicText(
                    text = SettingsLabels.TITLE.uppercase(),
                    style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                FormSectionLabel(text = SettingsLabels.APPEARANCE_SECTION)
                ThemeModeSelector(
                    selected = themeMode,
                    onSelect = onThemeModeSelected,
                )
            }

            BaseCurrencyCard(
                currency = state.baseCurrency,
                onSelectCurrency = onBaseCurrencySelected,
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                FormSectionLabel(text = SettingsLabels.SECURITY_SECTION)
                SecurityRow()
            }

            AppInfo(version = state.appVersion)

            Spacer(modifier = Modifier.height(dockClearance + spacing.xl))
        }

        val targetIndex = editingPresetIndex
        val targetPreset = targetIndex?.let { widgetPresets.getOrNull(it) }
        NoMoneyBottomSheet(
            visible = targetIndex != null && targetPreset != null,
            onDismiss = { editingPresetIndex = null },
        ) {
            if (targetIndex != null && targetPreset != null) {
                EditWidgetPresetSheet(
                    preset = targetPreset,
                    onSave = { updated ->
                        onWidgetPresetSaved(targetIndex, updated)
                        editingPresetIndex = null
                    },
                )
            }
        }
    }
}

@Composable
private fun ThemeModeSelector(
    selected: AppThemeMode,
    onSelect: (AppThemeMode) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    val options = listOf(
        AppThemeMode.SYSTEM to SettingsLabels.THEME_SYSTEM,
        AppThemeMode.DARK to SettingsLabels.THEME_DARK,
        AppThemeMode.LIGHT to SettingsLabels.THEME_LIGHT,
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(NoMoneyTheme.shapes.pill, SurfaceRole.Card))
            .padding(spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        options.forEach { (mode, label) ->
            val active = selected == mode
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(if (active) colors.surface3 else Color.Transparent, NoMoneyTheme.shapes.pill)
                    .clickable { onSelect(mode) }
                    .padding(vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (active) {
                    Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                }
                BasicText(
                    text = label.uppercase(),
                    style = typography.monoLabel.copy(
                        color = if (active) colors.onSurface else colors.onSurfaceVariant,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun WidgetPresetsSection(
    presets: List<WidgetPresetItem>,
    onPresetClick: (Int) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.card)
                .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Card))
                .padding(horizontal = spacing.xl, vertical = spacing.sm),
        ) {
            presets.forEachIndexed { index, preset ->
                if (index > 0) NothingDottedHorizontalDivider()
                val symbol = when (preset.currency) {
                    "VES" -> "Bs."
                    "USDT" -> "₮"
                    "EUR" -> "€"
                    else -> "$"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPresetClick(index) }
                        .padding(vertical = spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = preset.title,
                            style = typography.bodyStrong.copy(color = colors.onSurface),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        BasicText(
                            text = "${preset.category.uppercase()} · ${preset.currency}",
                            style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                            maxLines = 1,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = "$symbol ${preset.amount}",
                            style = typography.bodyStrong.copy(fontSize = 15.sp, color = colors.onSurface),
                            maxLines = 1,
                        )
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.CaretRight,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            size = 15.dp,
                        )
                    }
                }
            }
        }
        BasicText(
            text = SettingsLabels.WIDGET_PRESETS_HINT,
            style = typography.caption.copy(color = colors.onSurface3),
        )
    }
}

@Composable
private fun EditWidgetPresetSheet(
    preset: WidgetPresetItem,
    onSave: (WidgetPresetItem) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var title by remember(preset) { mutableStateOf(preset.title) }
    var amount by remember(preset) { mutableStateOf(preset.amount) }
    var currency by remember(preset) { mutableStateOf(preset.currency) }
    var category by remember(preset) { mutableStateOf(preset.category) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(
            text = SettingsLabels.EDIT_PRESET_TITLE,
            style = typography.title.copy(color = colors.onSurface),
        )

        SettingsSheetField(
            label = SettingsLabels.PRESET_NAME_LABEL,
            value = title,
            placeholder = "Ej. Café",
            onValueChange = { title = it },
        )

        SettingsSheetField(
            label = SettingsLabels.PRESET_AMOUNT_LABEL,
            value = amount,
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal,
            onValueChange = { amount = it },
        )

        BasicText(
            text = SettingsLabels.PRESET_CURRENCY_LABEL,
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf("USD", "VES", "USDT").forEach { code ->
                val selected = currency == code
                Row(
                    modifier = Modifier
                        .clip(NoMoneyTheme.shapes.pill)
                        .background(if (selected) colors.surface3 else colors.surfaceVariant, NoMoneyTheme.shapes.pill)
                        .clickable { currency = code }
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) {
                        Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                    }
                    BasicText(
                        text = code,
                        style = typography.caption.copy(color = if (selected) colors.onSurface else colors.onSurfaceVariant),
                    )
                }
            }
        }

        SettingsSheetField(
            label = SettingsLabels.PRESET_CATEGORY_LABEL,
            value = category,
            placeholder = "Ej. Comida",
            onValueChange = { category = it },
        )

        val valid = title.trim().isNotEmpty() && amount.trim().isNotEmpty()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.pill)
                .background(if (valid) colors.primary else colors.surfaceVariant, NoMoneyTheme.shapes.pill)
                .clickable(enabled = valid) {
                    onSave(
                        WidgetPresetItem(
                            title = title.trim(),
                            amount = amount.trim().replace(',', '.'),
                            currency = currency,
                            category = category.trim().ifEmpty { title.trim() },
                        ),
                    )
                }
                .padding(vertical = spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = SettingsLabels.PRESET_SAVE_CTA,
                style = typography.monoLabel.copy(
                    color = if (valid) onColorFor(colors.primary) else colors.onSurface3,
                ),
            )
        }

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun SettingsSheetField(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        BasicText(text = label, style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(colors.primary),
            textStyle = typography.bodyStrong.copy(color = colors.onSurface),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceVariant, NoMoneyTheme.shapes.formCard)
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    BasicText(text = placeholder, style = typography.body.copy(color = colors.onSurface3))
                }
                inner()
            },
        )
    }
}

@Composable
private fun BaseCurrencyCard(
    currency: CurrencyDefinition,
    onSelectCurrency: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        FormSectionLabel(text = SettingsLabels.BASE_CURRENCY_LABEL.uppercase())
        NothingDottedHorizontalDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.Coin,
                    contentDescription = null,
                    tint = colors.primary,
                    size = 18.dp,
                )
                BasicText(
                    text = "${currency.code} · ${currency.displayName}",
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                listOf("USD", "VES", "USDT", "EUR").forEach { code ->
                    val active = currency.code.equals(code, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(NoMoneyTheme.shapes.pill)
                            .background(if (active) colors.surface3.copy(alpha = 0.70f) else colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                            .clickable { onSelectCurrency(code) }
                            .padding(vertical = spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (active) {
                            Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                        }
                        BasicText(
                            text = code,
                            style = typography.monoLabel.copy(
                                color = if (active) colors.onSurface else colors.onSurfaceVariant,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            BasicText(
                text = "Los movimientos conservan su moneda original; los totales y reportes se consolidan en esta divisa.",
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        }
        NothingDottedHorizontalDivider()
    }
}

@Composable
private fun SecurityRow() {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing

    Column(modifier = Modifier.fillMaxWidth()) {
        NothingDottedHorizontalDivider()
        Column(
            modifier = Modifier
                .alpha(NoMoneyOpacity.disabled)
                .padding(vertical = spacing.xs),
        ) {
            DetailRow(
                label = SettingsLabels.SECURITY_TITLE,
                value = SettingsLabels.SECURITY_SUBTITLE,
                showDivider = false,
                leading = {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.Fingerprint,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                },
                trailing = {
                    StatusBadge(
                        text = SettingsLabels.SECURITY_COMING_SOON,
                        colors = NoMoneyTheme.semanticColors.adjustment,
                    )
                },
            )
        }
        NothingDottedHorizontalDivider()
    }
}

@Composable
private fun AppInfo(version: String) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    Column(
        modifier = Modifier.fillMaxWidth().padding(top = spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        NoMoneyMascot(
            emote = NoMoneyEmote.Resting,
            contentDescription = SettingsLabels.MASCOT_DESCRIPTION,
        )
        BasicText(
            text = "${SettingsLabels.APP_NAME} $version",
            style = typography.body.copy(
                color = colors.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
        )
        BasicText(
            text = SettingsLabels.TAGLINE,
            style = typography.caption.copy(color = colors.onSurface3, textAlign = TextAlign.Center),
        )
    }
}
