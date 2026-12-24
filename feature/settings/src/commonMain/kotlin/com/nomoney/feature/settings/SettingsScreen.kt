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
import com.nomoney.ui.toggle.NoMoneySwitch

data class SettingsSecurityUiState(
    val lockEnabled: Boolean = false,
    val biometricEnabled: Boolean = true,
    val pinConfigured: Boolean = false,
    val hideInRecents: Boolean = false,
    val databaseEncrypted: Boolean = true,
)

enum class AppThemeMode { SYSTEM, DARK, LIGHT }

enum class FeedbackSoundStyle(val label: String) {
    NOTHING_CHIME("Chime"),
    DOT_POP("Pop"),
    COIN_BELL("Campana"),
    SILENT("Silencio"),
    SYSTEM_TONE("Del teléfono"),
}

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
    feedbackSoundStyle: FeedbackSoundStyle = FeedbackSoundStyle.NOTHING_CHIME,
    onFeedbackSoundStyleSelected: (FeedbackSoundStyle) -> Unit = {},
    systemToneName: String? = null,
    onPickSystemTone: () -> Unit = {},
    onBaseCurrencySelected: (String) -> Unit = {},
    widgetPresets: List<WidgetPresetItem> = emptyList(),
    onWidgetPresetSaved: (index: Int, preset: WidgetPresetItem) -> Unit = { _, _ -> },
    security: SettingsSecurityUiState = SettingsSecurityUiState(),
    onToggleLock: (Boolean) -> Unit = {},
    onSavePin: (String) -> Unit = {},
    onToggleBiometric: (Boolean) -> Unit = {},
    onToggleHideInRecents: (Boolean) -> Unit = {},
    notificationListenerEnabled: Boolean = false,
    onOpenNotificationListenerSettings: () -> Unit = {},
    microphonePermissionGranted: Boolean = false,
    onRequestMicrophonePermission: () -> Unit = {},
    onOpenGlyphToysManager: () -> Unit = {},
    onPreviewGlyphAnimation: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    localIntelligenceContent: (@Composable () -> Unit)? = null,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing
    var editingPresetIndex by remember { mutableStateOf<Int?>(null) }
    var showPinSetupSheet by remember { mutableStateOf(false) }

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

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                FormSectionLabel(text = "TONO DE CONFIRMACIÓN")
                FeedbackSoundSelector(
                    selected = feedbackSoundStyle,
                    onSelect = onFeedbackSoundStyleSelected,
                )
                SystemTonePickerRow(
                    isSelected = feedbackSoundStyle == FeedbackSoundStyle.SYSTEM_TONE,
                    toneName = systemToneName,
                    onClick = onPickSystemTone,
                )
            }

            BaseCurrencyCard(
                currency = state.baseCurrency,
                onSelectCurrency = onBaseCurrencySelected,
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                FormSectionLabel(text = SettingsLabels.SECURITY_SECTION)
                SecuritySection(
                    security = security,
                    onToggleLock = { enabled ->
                        if (enabled && !security.pinConfigured) {
                            showPinSetupSheet = true
                        } else {
                            onToggleLock(enabled)
                        }
                    },
                    onConfigurePin = { showPinSetupSheet = true },
                    onToggleBiometric = onToggleBiometric,
                    onToggleHideInRecents = onToggleHideInRecents,
                    notificationListenerEnabled = notificationListenerEnabled,
                    onOpenNotificationListenerSettings = onOpenNotificationListenerSettings,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                FormSectionLabel(text = "GLYPH MATRIX")
                GlyphSection(
                    microphonePermissionGranted = microphonePermissionGranted,
                    onRequestMicrophonePermission = onRequestMicrophonePermission,
                    onOpenGlyphToysManager = onOpenGlyphToysManager,
                    onPreviewGlyphAnimation = onPreviewGlyphAnimation,
                )
            }

            localIntelligenceContent?.invoke()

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

        NoMoneyBottomSheet(
            visible = showPinSetupSheet,
            onDismiss = { showPinSetupSheet = false },
        ) {
            PinSetupSheetContent(
                isChanging = security.pinConfigured,
                onSavePin = { pin ->
                    onSavePin(pin)
                    showPinSetupSheet = false
                },
            )
        }
    }
}

@Composable
private fun FeedbackSoundSelector(
    selected: FeedbackSoundStyle,
    onSelect: (FeedbackSoundStyle) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(NoMoneyTheme.shapes.pill, SurfaceRole.Card))
            .padding(spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        listOf(
            FeedbackSoundStyle.NOTHING_CHIME,
            FeedbackSoundStyle.DOT_POP,
            FeedbackSoundStyle.COIN_BELL,
            FeedbackSoundStyle.SILENT,
        ).forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(
                        color = if (isSelected) colors.primary.copy(alpha = 0.70f) else Color.Transparent,
                        shape = NoMoneyTheme.shapes.pill,
                    )
                    .clickable { onSelect(option) }
                    .padding(vertical = spacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = option.label.uppercase(),
                    style = typography.monoLabel.copy(
                        fontSize = 10.sp,
                        color = if (isSelected) onColorFor(colors.primary) else colors.onSurfaceVariant,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SystemTonePickerRow(
    isSelected: Boolean,
    toneName: String?,
    onClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isSelected) {
                    Modifier
                        .clip(NoMoneyTheme.shapes.pill)
                        .background(colors.primary.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                } else {
                    style.surfaceModifier(NoMoneyTheme.shapes.pill, SurfaceRole.Card)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = if (isSelected && !toneName.isNullOrBlank()) {
                "TONO NATIVO · ${toneName.uppercase()}"
            } else {
                "ELEGIR TONO DEL TELÉFONO"
            },
            style = typography.monoLabel.copy(
                fontSize = 10.sp,
                color = if (isSelected) onColorFor(colors.primary) else colors.onSurface,
            ),
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        BasicText(
            text = "→",
            style = typography.monoLabel.copy(
                color = if (isSelected) onColorFor(colors.primary) else colors.primary,
            ),
        )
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
private fun SecuritySection(
    security: SettingsSecurityUiState,
    onToggleLock: (Boolean) -> Unit,
    onConfigurePin: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleHideInRecents: (Boolean) -> Unit,
    notificationListenerEnabled: Boolean,
    onOpenNotificationListenerSettings: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(modifier = Modifier.fillMaxWidth()) {
        NothingDottedHorizontalDivider()
        DetailRow(
            label = "Bloqueo de aplicación",
            value = if (security.lockEnabled) "Activo · PIN requerido al abrir" else "Protege tus finanzas con PIN o huella",
            showDivider = false,
            leading = {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.Fingerprint,
                    contentDescription = null,
                    tint = if (security.lockEnabled) colors.primary else colors.onSurfaceVariant,
                )
            },
            trailing = {
                NoMoneySwitch(
                    checked = security.lockEnabled,
                    onCheckedChange = onToggleLock,
                )
            },
        )
        if (security.pinConfigured) {
            NothingDottedHorizontalDivider()
            DetailRow(
                label = "Desbloqueo biométrico",
                value = "Huella o reconocimiento facial",
                showDivider = false,
                trailing = {
                    NoMoneySwitch(
                        checked = security.biometricEnabled,
                        onCheckedChange = onToggleBiometric,
                    )
                },
            )
            NothingDottedHorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onConfigurePin)
                    .padding(vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "Cambiar PIN",
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
                BasicText(
                    text = "CONFIGURAR →",
                    style = typography.monoLabel.copy(color = colors.primary),
                )
            }
        }
        NothingDottedHorizontalDivider()
        DetailRow(
            label = "Ocultar en apps recientes",
            value = "Bloquea capturas y vista previa",
            showDivider = false,
            trailing = {
                NoMoneySwitch(
                    checked = security.hideInRecents,
                    onCheckedChange = onToggleHideInRecents,
                )
            },
        )
        NothingDottedHorizontalDivider()
        DetailRow(
            label = "Cifrado de base de datos",
            value = "SQLCipher AES-256 · Keystore",
            showDivider = false,
            trailing = {
                StatusBadge(
                    text = if (security.databaseEncrypted) "ACTIVO" else "INACTIVO",
                    colors = NoMoneyTheme.semanticColors.income,
                )
            },
        )
        NothingDottedHorizontalDivider()
        Box(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenNotificationListenerSettings)) {
            DetailRow(
                label = "Detección de notificaciones bancarias",
                value = "BDV · Mercantil · Tesoro · Bancamiga · BVC · Binance",
                showDivider = false,
                trailing = {
                    StatusBadge(
                        text = if (notificationListenerEnabled) "ACTIVO" else "ACTIVAR",
                        colors = if (notificationListenerEnabled) {
                            NoMoneyTheme.semanticColors.income
                        } else {
                            NoMoneyTheme.semanticColors.adjustment
                        },
                    )
                },
            )
        }
        NothingDottedHorizontalDivider()
    }
}

@Composable
private fun PinSetupSheetContent(
    isChanging: Boolean,
    onSavePin: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(
            text = if (isChanging) "CAMBIAR PIN" else "CONFIGURAR PIN",
            style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
        )
        SettingsSheetField(
            label = "PIN (4 A 8 DÍGITOS)",
            value = pin,
            placeholder = "Ej. 1234",
            keyboardType = KeyboardType.NumberPassword,
            onValueChange = { input ->
                pin = input.filter { it.isDigit() }.take(8)
                error = null
            },
        )
        SettingsSheetField(
            label = "CONFIRMAR PIN",
            value = confirmPin,
            placeholder = "Repite el PIN",
            keyboardType = KeyboardType.NumberPassword,
            onValueChange = { input ->
                confirmPin = input.filter { it.isDigit() }.take(8)
                error = null
            },
        )
        if (error != null) {
            BasicText(
                text = error!!,
                style = typography.caption.copy(color = colors.primary),
            )
        }
        val canSubmit = pin.length in 4..8 && confirmPin.length in 4..8
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.pill)
                .background(if (canSubmit) colors.primary else colors.surfaceVariant, NoMoneyTheme.shapes.pill)
                .clickable(enabled = canSubmit) {
                    if (pin != confirmPin) {
                        error = "Los PIN no coinciden."
                    } else {
                        onSavePin(pin)
                    }
                }
                .padding(vertical = spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = "GUARDAR PIN",
                style = typography.monoLabel.copy(
                    color = if (canSubmit) onColorFor(colors.primary) else colors.onSurface3,
                ),
            )
        }
        Spacer(modifier = Modifier.height(dockClearance))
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

@Composable
private fun GlyphSection(
    microphonePermissionGranted: Boolean,
    onRequestMicrophonePermission: () -> Unit,
    onOpenGlyphToysManager: () -> Unit,
    onPreviewGlyphAnimation: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Card))
            .padding(spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenGlyphToysManager)
                .padding(vertical = spacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = "Activar NoMoney Glyph Toy",
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
                BasicText(
                    text = "Abre el gestor de Glyph Toys para añadir NoMoney al carrusel.",
                    style = typography.caption.copy(color = colors.onSurfaceVariant),
                )
            }
            BasicText(
                text = "ABRIR",
                style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.primary),
            )
        }

        NothingDottedHorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onRequestMicrophonePermission)
                .padding(vertical = spacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = "Dictado por voz (mantener pulsado)",
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
                BasicText(
                    text = if (microphonePermissionGranted) {
                        "Micrófono permitido · crea borrador en 1 toque"
                    } else {
                        "Permite el micrófono para dictar gastos desde el botón Glyph."
                    },
                    style = typography.caption.copy(color = colors.onSurfaceVariant),
                )
            }
            BasicText(
                text = if (microphonePermissionGranted) "ACTIVO" else "PERMITIR",
                style = typography.monoLabel.copy(
                    fontSize = 10.sp,
                    color = if (microphonePermissionGranted) colors.onSurface else colors.primary,
                ),
            )
        }

        NothingDottedHorizontalDivider()

        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BasicText(
                text = "PROBAR ANIMACIÓN EN MATRIZ",
                style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
            )
            val previews = listOf(
                "IDLE" to "MINT",
                "VOICE" to "REC",
                "PROCESS" to "PRINT",
                "DRAFT" to "CLIP",
                "SAVED" to "VAULT",
                "ERROR" to "JAM",
                "BANK" to "TERMINAL",
                "PENDING" to "HOLD",
                "BUDGET" to "METER",
                "GOAL" to "TROPHY",
                "DUE" to "ALARM",
            )
            // Reuse the existing preview pill treatment; wrap into three-column rows.
            previews.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    row.forEach { (key, label) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(NoMoneyTheme.shapes.pill)
                                .background(colors.primary.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                                .clickable { onPreviewGlyphAnimation(key) }
                                .padding(vertical = spacing.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = label,
                                style = typography.monoLabel.copy(
                                    fontSize = 9.5.sp,
                                    color = onColorFor(colors.primary),
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
