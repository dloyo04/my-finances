package com.nomoney.feature.rates

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.nomoney.ui.loading.MatrixOrbit
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowRight
import com.adamglin.phosphoricons.regular.ArrowsClockwise
import com.adamglin.phosphoricons.regular.ArrowsLeftRight
import com.adamglin.phosphoricons.regular.Backspace
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Copy
import com.adamglin.phosphoricons.regular.DeviceMobile
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.ShareNetwork
import com.adamglin.phosphoricons.regular.Trash
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet
import com.nomoney.ui.modal.NothingFullScreenForm
import org.koin.compose.viewmodel.koinViewModel

private val calcCardPadding: Dp = 20.dp
private val headerCircleSize: Dp = 38.dp
private val actionCircleSize: Dp = 34.dp
private val swapCircleSize: Dp = 38.dp
private val calcKeyHeight: Dp = 48.dp
private val operatorKeyHeight: Dp = 40.dp
private val inputFigureSize = 28.sp
private val outputFigureSize = 32.sp
private val keypadFontSize = 19.sp

private enum class ConverterSheet { None, PickFrom, PickTo, PagoMovil }

@Composable
fun ConverterRoute(
    onLogAmount: (amount: String, currencyCode: String) -> Unit = { _, _ -> },
    onCopyText: (String) -> Unit = {},
    onShareText: (String) -> Unit = {},
    pagoMovilProfiles: List<PagoMovilProfile> = emptyList(),
    onSavePagoMovilProfile: (PagoMovilProfile) -> Unit = {},
    onDeletePagoMovilProfile: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ConverterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ConverterScreen(
        state = state,
        pagoMovilProfiles = pagoMovilProfiles,
        onFromCurrencySelected = viewModel::selectFromCurrency,
        onToCurrencySelected = viewModel::selectToCurrency,
        onSwap = viewModel::swapCurrencies,
        onKeyPressed = viewModel::pressKey,
        onRefresh = viewModel::refreshRates,
        onCopyResult = {
            val text = state.outputText.ifBlank { state.evaluatedInputText }
            onCopyText("${state.toCurrency.symbol} $text")
        },
        onShareResult = {
            val out = state.outputText.ifBlank { state.evaluatedInputText }
            val rateLine = state.unitRateText?.let { "\nTasa: $it" }.orEmpty()
            val dateLine = state.rates.lastDate?.let { " ($it)" }.orEmpty()
            onShareText("${state.fromCurrency.symbol} ${state.evaluatedInputText} = ${state.toCurrency.symbol} $out$rateLine$dateLine")
        },
        onSavePagoMovilProfile = onSavePagoMovilProfile,
        onDeletePagoMovilProfile = onDeletePagoMovilProfile,
        onSharePagoMovil = { profile ->
            val bsAmount = state.vesEquivalentText.ifBlank { state.outputText }
            val msg = buildString {
                appendLine("Datos Pago Móvil (${profile.alias})")
                appendLine("Banco: ${profile.bank}")
                appendLine("Teléfono: ${profile.phone}")
                appendLine("C.I./RIF: ${profile.documentId}")
                if (bsAmount.isNotBlank()) {
                    append("Monto exacto: Bs. $bsAmount")
                }
            }
            onShareText(msg)
        },
        onCopyPagoMovil = { profile ->
            val bsAmount = state.vesEquivalentText.ifBlank { state.outputText }
            val msg = buildString {
                append("${profile.bank} · ${profile.phone} · ${profile.documentId}")
                if (bsAmount.isNotBlank()) append(" · Bs. $bsAmount")
            }
            onCopyText(msg)
        },
        onLogAmount = {
            val amount = state.outputText.ifBlank { state.evaluatedInputText }
            val currency = if (state.outputText.isNotBlank()) state.toCurrency.code else state.fromCurrency.code
            onLogAmount(amount, currency)
        },
        modifier = modifier,
    )
}

@Composable
fun ConverterScreen(
    state: ConverterUiState,
    pagoMovilProfiles: List<PagoMovilProfile> = emptyList(),
    onFromCurrencySelected: (ConverterField) -> Unit,
    onToCurrencySelected: (ConverterField) -> Unit,
    onSwap: () -> Unit,
    onKeyPressed: (String) -> Unit,
    onRefresh: () -> Unit,
    onCopyResult: () -> Unit = {},
    onShareResult: () -> Unit = {},
    onSavePagoMovilProfile: (PagoMovilProfile) -> Unit = {},
    onDeletePagoMovilProfile: (String) -> Unit = {},
    onSharePagoMovil: (PagoMovilProfile) -> Unit = {},
    onCopyPagoMovil: (PagoMovilProfile) -> Unit = {},
    onLogAmount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    var activeSheet by remember { mutableStateOf(ConverterSheet.None) }
    var copiedBanner by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
        ) {
            // Header: Red dot + Ndot57 "CONVERSOR" + Pago Móvil + Refresh
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                    BasicText(
                        text = "CONVERSOR",
                        style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(NoMoneyTheme.shapes.pill)
                            .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                            .clickable { activeSheet = ConverterSheet.PagoMovil }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.DeviceMobile,
                            contentDescription = "Perfiles de Pago Móvil",
                            tint = colors.onSurface,
                            size = 15.dp,
                        )
                        BasicText(
                            text = "PAGO MÓVIL",
                            style = typography.monoLabel.copy(color = colors.onSurface),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(headerCircleSize)
                            .clip(CircleShape)
                            .then(style.surfaceModifier(CircleShape, SurfaceRole.Button, tint = colors.surfaceVariant))
                            .clickable(enabled = !state.isSyncing, onClick = onRefresh),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.isSyncing) {
                            MatrixOrbit(Modifier.size(spacing.xl).semantics {
                                contentDescription = "Actualizando tasas"
                                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                            })
                        } else {
                            NoMoneyIcon(
                                icon = PhosphorIcons.Regular.ArrowsClockwise,
                                contentDescription = "Actualizar tasas",
                                tint = colors.onSurface,
                                size = 16.dp,
                            )
                        }
                    }
                }
            }

            // Vertically centered calculator stage between header and bottom dock
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = dockClearance),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.lg, Alignment.CenterVertically),
                ) {
                    // Compact Display Card: 2 dropdown selectors + swap + big numbers + Copy/Share
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Card))
                    .padding(calcCardPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                // Top row: FROM dropdown <-> SWAP <-> TO dropdown
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CurrencyDropdownButton(
                        field = state.fromCurrency,
                        onClick = { activeSheet = ConverterSheet.PickFrom },
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(swapCircleSize)
                            .clip(CircleShape)
                            .background(colors.primary, CircleShape)
                            .clickable(onClick = onSwap),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.ArrowsLeftRight,
                            contentDescription = "Invertir monedas",
                            tint = onColorFor(colors.primary),
                            size = 16.dp,
                        )
                    }
                    CurrencyDropdownButton(
                        field = state.toCurrency,
                        onClick = { activeSheet = ConverterSheet.PickTo },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Input expression & evaluated figure
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(
                        text = "${state.fromCurrency.symbol} ${state.expressionText}",
                        style = typography.display.copy(
                            fontSize = inputFigureSize,
                            color = colors.onSurfaceVariant,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Nothing dotted separator echoing ConverterWidget
                NothingDottedHorizontalDivider()

                // Output figure + 1-tap Copy & Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Box(
                            modifier = Modifier
                                .size(actionCircleSize)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant, CircleShape)
                                .clickable {
                                    onCopyResult()
                                    copiedBanner = true
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            NoMoneyIcon(
                                icon = if (copiedBanner) PhosphorIcons.Regular.Check else PhosphorIcons.Regular.Copy,
                                contentDescription = "Copiar resultado",
                                tint = if (copiedBanner) semanticColors.income.fg else colors.onSurface,
                                size = 16.dp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(actionCircleSize)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant, CircleShape)
                                .clickable(onClick = onShareResult),
                            contentAlignment = Alignment.Center,
                        ) {
                            NoMoneyIcon(
                                icon = PhosphorIcons.Regular.ShareNetwork,
                                contentDescription = "Compartir resultado",
                                tint = colors.onSurface,
                                size = 16.dp,
                            )
                        }
                    }

                    BasicText(
                        text = "${state.toCurrency.symbol} ${state.outputText.ifBlank { "--.--" }}",
                        style = typography.display.copy(
                            fontSize = outputFigureSize,
                            color = colors.onSurface,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Rate + update date metadata line
                val metaLine = buildString {
                    append(state.unitRateText ?: "SIN TASA DISPONIBLE")
                    state.rates.lastDate?.let { append(" · $it") }
                }
                BasicText(
                    text = metaLine,
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (state.syncError != null) {
                BasicText(
                    text = state.syncError.uppercase(),
                    modifier = Modifier.padding(horizontal = spacing.xs),
                    style = typography.monoLabel.copy(color = semanticColors.expense.fg),
                )
            }

            // Math Operator Row: ÷  ×  -  +
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                listOf("÷", "×", "-", "+").forEach { op ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(operatorKeyHeight)
                            .clip(NoMoneyTheme.shapes.pill)
                            .background(colors.surface3.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                            .clickable {
                                copiedBanner = false
                                onKeyPressed(op)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = if (op == "-") "−" else op,
                            style = typography.bodyStrong.copy(fontSize = 18.sp, color = colors.onSurface),
                        )
                    }
                }
            }

            // Unified 1-2-3 Top Keypad (matches Quick Entry) + right action column (C, ⌫, =)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                val rows = listOf(
                    listOf("1", "2", "3", "C"),
                    listOf("4", "5", "6", "del"),
                    listOf("7", "8", "9", "="),
                    listOf(".", "0", "00"),
                )
                rows.forEachIndexed { rowIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        row.forEach { key ->
                            val isClear = key == "C"
                            val isEquals = key == "="
                            val isUtility = isClear || isEquals || key == "del"
                            val keyWeight = if (rowIdx == 3 && key == "00") 2f else 1f
                            val bg = when {
                                isEquals -> colors.surface3
                                isUtility -> colors.surfaceVariant
                                else -> colors.surface
                            }
                            val fg = when {
                                isClear -> colors.primary
                                else -> colors.onSurface
                            }
                            Box(
                                modifier = Modifier
                                    .weight(keyWeight)
                                    .height(calcKeyHeight)
                                    .clip(NoMoneyTheme.shapes.pill)
                                    .then(
                                        if (!isUtility) {
                                            style.surfaceModifier(NoMoneyTheme.shapes.pill, SurfaceRole.Card)
                                        } else {
                                            Modifier.background(bg, NoMoneyTheme.shapes.pill)
                                        },
                                    )
                                    .clickable {
                                        copiedBanner = false
                                        onKeyPressed(key)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (key == "del") {
                                    NoMoneyIcon(
                                        icon = PhosphorIcons.Regular.Backspace,
                                        contentDescription = "Borrar",
                                        tint = colors.onSurface,
                                        size = 19.dp,
                                    )
                                } else {
                                    BasicText(
                                        text = key,
                                        style = typography.bodyStrong.copy(
                                            fontSize = keypadFontSize,
                                            color = fg,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary CTA: Log this amount
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(colors.primary.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                    .clickable(onClick = onLogAmount)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "ANOTAR ESTE MONTO",
                    style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
                )
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.ArrowRight,
                    contentDescription = null,
                    tint = onColorFor(colors.primary),
                    size = 15.dp,
                )
            }
                }
            }
        }

        // Sheet: Currency Picker (From / To)
        NoMoneyBottomSheet(
            visible = activeSheet == ConverterSheet.PickFrom || activeSheet == ConverterSheet.PickTo,
            onDismiss = { activeSheet = ConverterSheet.None },
        ) {
            val isFrom = activeSheet == ConverterSheet.PickFrom
            val selected = if (isFrom) state.fromCurrency else state.toCurrency
            CurrencyPickerSheetContent(
                title = if (isFrom) "Moneda origen" else "Moneda destino",
                selected = selected,
                rates = state.rates,
                onSelect = { chosen ->
                    if (isFrom) onFromCurrencySelected(chosen) else onToCurrencySelected(chosen)
                    activeSheet = ConverterSheet.None
                },
            )
        }

        // Full-Screen Nothing OS Form: Pago Móvil Profiles
        NothingFullScreenForm(
            visible = activeSheet == ConverterSheet.PagoMovil,
            title = "PAGO MÓVIL",
            onDismiss = { activeSheet = ConverterSheet.None },
        ) {
            PagoMovilSheetContent(
                profiles = pagoMovilProfiles,
                vesAmountText = state.vesEquivalentText,
                onCopy = {
                    onCopyPagoMovil(it)
                    activeSheet = ConverterSheet.None
                },
                onShare = {
                    onSharePagoMovil(it)
                    activeSheet = ConverterSheet.None
                },
                onSaveProfile = onSavePagoMovilProfile,
                onDeleteProfile = onDeletePagoMovilProfile,
            )
        }
    }
}

@Composable
private fun CurrencyDropdownButton(
    field: ConverterField,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = modifier
            .clip(NoMoneyTheme.shapes.pill)
            .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
            BasicText(
                text = "${field.symbol} ${field.code}",
                style = typography.monoLabel.copy(color = colors.onSurface),
                maxLines = 1,
            )
        }
        NoMoneyIcon(
            icon = PhosphorIcons.Regular.CaretDown,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            size = 14.dp,
        )
    }
}

@Composable
private fun CurrencyPickerSheetContent(
    title: String,
    selected: ConverterField,
    rates: LiveRatesSnapshot,
    onSelect: (ConverterField) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        BasicText(text = title, style = typography.title.copy(color = colors.onSurface))
        Spacer(modifier = Modifier.height(spacing.xs))
        ConverterField.entries.forEach { field ->
            val active = field == selected
            val rateNote = when (field) {
                ConverterField.USD -> rates.bcvUsdFormatted?.let { "Bs. $it" } ?: "—"
                ConverterField.EUR -> rates.bcvEurFormatted?.let { "Bs. $it" } ?: "—"
                ConverterField.USDT -> rates.usdtFormatted?.let { "Bs. $it" } ?: "—"
                ConverterField.VES -> "Base local"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.formCard)
                    .background(if (active) colors.surface3 else colors.surfaceVariant, NoMoneyTheme.shapes.formCard)
                    .clickable { onSelect(field) }
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(
                        text = "${field.symbol} ${field.code} · ${field.displayName}",
                        style = typography.bodyStrong.copy(color = colors.onSurface),
                    )
                    BasicText(
                        text = rateNote,
                        style = typography.caption.copy(color = colors.onSurfaceVariant),
                    )
                }
                if (active) {
                    Box(modifier = Modifier.size(8.dp).background(colors.primary, CircleShape))
                }
            }
        }
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun PagoMovilSheetContent(
    profiles: List<PagoMovilProfile>,
    vesAmountText: String,
    onCopy: (PagoMovilProfile) -> Unit,
    onShare: (PagoMovilProfile) -> Unit,
    onSaveProfile: (PagoMovilProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var creating by rememberSaveable { mutableStateOf(false) }
    var alias by rememberSaveable { mutableStateOf("") }
    var bank by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var docId by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = if (creating) "NUEVO PERFIL" else "PERFILES GUARDADOS",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant, CircleShape)
                    .clickable { creating = !creating },
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.Plus,
                    contentDescription = "Nuevo perfil",
                    tint = colors.onSurface,
                    size = 16.dp,
                )
            }
        }

        if (vesAmountText.isNotBlank()) {
            BasicText(
                text = "MONTO A COMPARTIR: BS. $vesAmountText",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
        }

        if (creating) {
            PagoMovilInput("ALIAS", alias, "Ej. Personal BDV") { alias = it }
            PagoMovilInput("BANCO", bank, "Ej. Banco de Venezuela (0102)") { bank = it }
            PagoMovilInput("TELÉFONO", phone, "Ej. 0414-1234567") { phone = it }
            PagoMovilInput("CÉDULA / RIF", docId, "Ej. V-12345678") { docId = it }

            val valid = bank.isNotBlank() && phone.isNotBlank() && docId.isNotBlank()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(if (valid) colors.primary else colors.surfaceVariant, NoMoneyTheme.shapes.pill)
                    .clickable(enabled = valid) {
                        onSaveProfile(
                            PagoMovilProfile(
                                id = "pm-${kotlin.time.Clock.System.now().toEpochMilliseconds()}",
                                alias = alias.trim().ifEmpty { bank.trim() },
                                bank = bank.trim(),
                                phone = phone.trim(),
                                documentId = docId.trim(),
                            ),
                        )
                        alias = ""
                        bank = ""
                        phone = ""
                        docId = ""
                        creating = false
                    }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "GUARDAR PERFIL",
                    style = typography.monoLabel.copy(
                        color = if (valid) onColorFor(colors.primary) else colors.onSurface3,
                    ),
                )
            }
        } else if (profiles.isEmpty()) {
            BasicText(
                text = "Aún no tienes perfiles guardados. Toca + para agregar tus datos de Pago Móvil y compartirlos junto al monto calculado.",
                style = typography.body.copy(color = colors.onSurfaceVariant),
            )
        } else {
            profiles.forEach { profile ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                        .padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = profile.alias,
                            style = typography.bodyStrong.copy(color = colors.onSurface),
                        )
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.Trash,
                            contentDescription = "Eliminar perfil",
                            tint = colors.onSurfaceVariant,
                            size = 16.dp,
                            modifier = Modifier.clickable { onDeleteProfile(profile.id) },
                        )
                    }
                    BasicText(
                        text = "${profile.bank} · ${profile.phone} · ${profile.documentId}",
                        style = typography.caption.copy(color = colors.onSurfaceVariant),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(NoMoneyTheme.shapes.pill)
                                .background(colors.surface3.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                                .clickable { onCopy(profile) }
                                .padding(vertical = spacing.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(text = "COPIAR", style = typography.monoLabel.copy(color = colors.onSurface))
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(NoMoneyTheme.shapes.pill)
                                .background(colors.primary.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                                .clickable { onShare(profile) }
                                .padding(vertical = spacing.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = "COMPARTIR",
                                style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun PagoMovilInput(
    label: String,
    value: String,
    placeholder: String,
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
            cursorBrush = SolidColor(colors.primary),
            textStyle = typography.bodyStrong.copy(color = colors.onSurface),
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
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
