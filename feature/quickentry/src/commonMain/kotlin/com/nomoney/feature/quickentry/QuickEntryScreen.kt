package com.nomoney.feature.quickentry

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Backspace
import com.adamglin.phosphoricons.regular.Calendar
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Lightning
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.adamglin.phosphoricons.regular.NotePencil
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Tag
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.TreeStructure
import com.adamglin.phosphoricons.regular.Wallet
import com.adamglin.phosphoricons.regular.X
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.DebtDirection
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet
import com.nomoney.ui.button.OutlinedButton
import com.nomoney.ui.form.rememberDatePickerLauncher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

private val keypadHeight: Dp = 50.dp
private val closeCircleSize: Dp = 36.dp
private val qeDisplayFontSize = 44.sp
private val qeSignFontSize = 28.sp
private val keypadFontSize = 20.sp
private val hintCalcMode = DecimalMode(decimalPrecision = 8, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)

private enum class QuickEntrySheet { None, ModePicker, CategoryPicker, DateTimePicker, Templates, TagsPicker, DebtPicker, SplitPicker }

private enum class QuickEntryInlineSelector { NONE, ACCOUNT, DESTINATION_ACCOUNT, CATEGORY }

@Composable
fun QuickEntryRoute(
    prefill: QuickEntryPrefill? = null,
    templates: List<QuickEntryTemplate> = emptyList(),
    onClose: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuickEntryViewModel = koinViewModel(),
) {
    LaunchedEffect(prefill) {
        if (prefill != null) {
            viewModel.applyPrefill(prefill)
        }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { feedback.error(it) }
    }
    QuickEntryScreen(
        state = state,
        templates = templates,
        onModeSelected = viewModel::setMode,
        onCurrencySelected = viewModel::setCurrency,
        onToggleRateSource = viewModel::toggleRateSource,
        onAccountSelected = viewModel::selectAccount,
        onDestinationAccountSelected = viewModel::selectDestinationAccount,
        onTransferReceivedChanged = viewModel::setTransferReceivedRaw,
        onTransferFeeChanged = viewModel::setTransferFeeRaw,
        onCategorySelected = viewModel::selectCategory,
        onCreateInlineCategory = { name, parentId, onResult ->
            viewModel.createInlineCategory(name, parentId) { err ->
                if (err == null) feedback.success("Categoría creada") else feedback.error(err)
                onResult(err)
            }
        },
        onAddTag = viewModel::addTag,
        onRemoveTag = viewModel::removeTag,
        onSetDebt = viewModel::setDebt,
        onSetSplitAllocations = viewModel::setSplitAllocations,
        onApplyTemplate = viewModel::applyTemplate,
        onToggleNote = viewModel::toggleNoteInput,
        onNoteChanged = viewModel::setNote,
        onDateTimeConfirmed = viewModel::setDateTime,
        onKeyPressed = viewModel::pressKey,
        onSave = { viewModel.save(onSaved) },
        onClose = onClose,
        modifier = modifier,
    )
}

@Composable
fun QuickEntryScreen(
    state: QuickEntryUiState,
    templates: List<QuickEntryTemplate> = emptyList(),
    onModeSelected: (QuickEntryMode) -> Unit,
    onCurrencySelected: (String) -> Unit,
    onToggleRateSource: () -> Unit,
    onAccountSelected: (String) -> Unit,
    onDestinationAccountSelected: (String) -> Unit,
    onTransferReceivedChanged: (String) -> Unit = {},
    onTransferFeeChanged: (String) -> Unit = {},
    onCategorySelected: (String) -> Unit,
    onCreateInlineCategory: (name: String, parentId: String?, onResult: (String?) -> Unit) -> Unit,
    onAddTag: (String) -> Unit = {},
    onRemoveTag: (String) -> Unit = {},
    onSetDebt: (enabled: Boolean, direction: DebtDirection, counterparty: String) -> Unit = { _, _, _ -> },
    onSetSplitAllocations: (List<QuickEntrySplitDraft>) -> Unit = {},
    onApplyTemplate: (QuickEntryTemplate) -> Unit,
    onToggleNote: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onDateTimeConfirmed: (date: LocalDate, hour: Int?, minute: Int?) -> Unit,
    onKeyPressed: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current
    val motion = NoMoneyTheme.motion

    var activeSheet by remember { mutableStateOf(QuickEntrySheet.None) }
    var openSelector by remember(state.mode) { mutableStateOf(QuickEntryInlineSelector.NONE) }
    var selectorQuery by remember(openSelector) { mutableStateOf("") }

    val signText = when (state.mode) {
        QuickEntryMode.EXPENSE -> "−"
        QuickEntryMode.INCOME -> "+"
        QuickEntryMode.TRANSFER -> "⇄"
    }
    val signColor = when (state.mode) {
        QuickEntryMode.EXPENSE -> semanticColors.expense.fg
        QuickEntryMode.INCOME -> semanticColors.income.fg
        QuickEntryMode.TRANSFER -> colors.onSurfaceVariant
    }

    val activeAccount = state.accounts.firstOrNull { it.id == state.selectedAccountId }
    val targetCategoryKind = if (state.mode == QuickEntryMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
    val kindCategories = state.categories.filter { it.kind == targetCategoryKind || it.kind == CategoryKind.BOTH }
    val rootCategories = kindCategories.filter { it.parentId == null }
    val selectedCategory = kindCategories.firstOrNull { it.id == state.selectedCategoryId }
    val activeRootId = selectedCategory?.parentId ?: selectedCategory?.id
    val dynamicSubcategories = remember(kindCategories, activeRootId) {
        if (activeRootId == null) emptyList() else kindCategories.filter { it.parentId == activeRootId }
    }

    val dateChipLabel = buildString {
        append(
            state.selectedDate?.toString() ?: "Hoy",
        )
        if (state.selectedHour != null && state.selectedMinute != null) {
            val hh = state.selectedHour.toString().padStart(2, '0')
            val mm = state.selectedMinute.toString().padStart(2, '0')
            append(" · $hh:$mm")
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            // Unified Nothing Top Bar: Close + Red dot + Ndot57 "REGISTRO" + Borderless 3-mode tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(closeCircleSize)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant, CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.X,
                            contentDescription = "Cerrar",
                            tint = colors.onSurface,
                            size = 16.dp,
                        )
                    }
                    Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                    BasicText(
                        text = "REGISTRO",
                        style = typography.display.copy(fontSize = 15.sp, color = colors.onSurface),
                    )
                }

                // Borderless GASTO · INGRESO · TRANSFER tabs with Signal Red active dot
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuickEntryMode.entries.forEach { tab ->
                        val active = state.mode == tab
                        val tabLabel = when (tab) {
                            QuickEntryMode.EXPENSE -> "GASTO"
                            QuickEntryMode.INCOME -> "INGRESO"
                            QuickEntryMode.TRANSFER -> "TRANSFER"
                        }
                        val tabColor = when {
                            active && tab == QuickEntryMode.INCOME -> semanticColors.income.fg
                            active -> colors.onSurface
                            else -> colors.onSurface3
                        }
                        Column(
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onModeSelected(tab) },
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            BasicText(
                                text = tabLabel,
                                style = typography.monoLabel.copy(fontSize = 9.5.sp, color = tabColor),
                            )
                            if (active) {
                                Box(modifier = Modifier.size(4.dp).background(colors.primary, CircleShape))
                            } else {
                                Spacer(modifier = Modifier.size(4.dp))
                            }
                        }
                    }
                }
            }

            // Vertically centered form body above keypad with generous breathing room
            val formScrollState = rememberScrollState()
            var selectorTopPx by remember { mutableIntStateOf(0) }
            LaunchedEffect(openSelector, formScrollState.maxValue) {
                if (openSelector != QuickEntryInlineSelector.NONE) {
                    formScrollState.scrollTo(selectorTopPx.coerceAtMost(formScrollState.maxValue))
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = maxHeight)
                        .verticalScroll(formScrollState)
                        .padding(vertical = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xl, Alignment.CenterVertically),
                ) {
                    // Borderless Hero Amount breathing directly on the dot-matrix canvas (matches widgets)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        BasicText(
                            text = signText,
                            style = typography.display.copy(fontSize = qeSignFontSize, color = signColor),
                        )
                        BasicText(
                            text = "${currencySymbolFor(state.currencyCode)} ${state.rawAmount}",
                            style = typography.display.copy(fontSize = qeDisplayFontSize, color = colors.onSurface),
                            maxLines = 1,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("USD", "VES", "USDT").forEach { code ->
                            val selected = state.currencyCode == code
                            Column(
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onCurrencySelected(code) },
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                BasicText(
                                    text = code,
                                    style = typography.monoLabel.copy(
                                        fontSize = 10.sp,
                                        color = if (selected) colors.onSurface else colors.onSurface3,
                                    ),
                                )
                                if (selected) {
                                    Box(modifier = Modifier.size(4.dp).background(colors.primary, CircleShape))
                                } else {
                                    Spacer(modifier = Modifier.size(4.dp))
                                }
                            }
                        }
                    }

                    BasicText(
                        text = rateHintText(state, activeAccount?.name),
                        style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                        maxLines = 1,
                    )
                }

                NothingDottedHorizontalDivider()

                // Side-by-side searchable dropdown selectors right below the amount
                Column(
                    modifier = Modifier.onPlaced { coords ->
                        selectorTopPx = coords.positionInParent().y.toInt()
                    },
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        QuickEntrySelectorToggle(
                            label = if (state.mode == QuickEntryMode.TRANSFER) "DESDE CUENTA" else "CUENTA",
                            value = activeAccount?.name ?: "Seleccionar",
                            expanded = openSelector == QuickEntryInlineSelector.ACCOUNT,
                            onClick = {
                                openSelector = if (openSelector == QuickEntryInlineSelector.ACCOUNT) {
                                    QuickEntryInlineSelector.NONE
                                } else {
                                    QuickEntryInlineSelector.ACCOUNT
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )

                        if (state.mode == QuickEntryMode.TRANSFER) {
                            val destAccount = state.accounts.firstOrNull { it.id == state.destinationAccountId }
                            QuickEntrySelectorToggle(
                                label = "HACIA CUENTA",
                                value = destAccount?.let { "${it.name} (${it.currency.value})" } ?: "Seleccionar",
                                expanded = openSelector == QuickEntryInlineSelector.DESTINATION_ACCOUNT,
                                onClick = {
                                    openSelector = if (openSelector == QuickEntryInlineSelector.DESTINATION_ACCOUNT) {
                                        QuickEntryInlineSelector.NONE
                                    } else {
                                        QuickEntryInlineSelector.DESTINATION_ACCOUNT
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            val categorySummary = when {
                                state.splitAllocations.size >= 2 -> "Dividido (${state.splitAllocations.size})"
                                selectedCategory != null -> selectedCategory.name
                                else -> "Seleccionar"
                            }
                            QuickEntrySelectorToggle(
                                label = "CATEGORÍA",
                                value = categorySummary,
                                expanded = openSelector == QuickEntryInlineSelector.CATEGORY,
                                onClick = {
                                    openSelector = if (openSelector == QuickEntryInlineSelector.CATEGORY) {
                                        QuickEntryInlineSelector.NONE
                                    } else {
                                        QuickEntryInlineSelector.CATEGORY
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = openSelector != QuickEntryInlineSelector.NONE,
                        enter = expandVertically(tween(motion.quick, easing = motion.enter)) +
                            fadeIn(tween(motion.quick, easing = motion.enter)),
                        exit = shrinkVertically(tween(motion.quick, easing = motion.exit)) +
                            fadeOut(tween(motion.quick, easing = motion.exit)),
                    ) {
                        when (openSelector) {
                            QuickEntryInlineSelector.ACCOUNT -> {
                                val q = selectorQuery.trim()
                                val filteredAccounts = remember(state.accounts, q) {
                                    if (q.isEmpty()) {
                                        state.accounts
                                    } else {
                                        state.accounts.filter {
                                            it.name.contains(q, ignoreCase = true) ||
                                                it.currency.value.contains(q, ignoreCase = true)
                                        }
                                    }
                                }
                                QuickEntryDropdownPanel(
                                    query = selectorQuery,
                                    onQueryChange = { selectorQuery = it },
                                    searchPlaceholder = "Buscar cuenta",
                                    searchContentDescription = "Buscar cuenta",
                                    emptyText = "Sin cuentas coincidentes",
                                    isEmpty = filteredAccounts.isEmpty(),
                                ) {
                                    filteredAccounts.forEach { acc ->
                                        QuickEntryDropdownOptionRow(
                                            title = acc.name,
                                            trailingMeta = acc.currency.value,
                                            selected = acc.id == state.selectedAccountId,
                                            onClick = {
                                                onAccountSelected(acc.id)
                                                openSelector = QuickEntryInlineSelector.NONE
                                            },
                                        )
                                    }
                                }
                            }
                            QuickEntryInlineSelector.DESTINATION_ACCOUNT -> {
                                val candidates = remember(state.accounts, state.selectedAccountId) {
                                    state.accounts.filter { it.id != state.selectedAccountId }
                                }
                                val q = selectorQuery.trim()
                                val filteredDest = remember(candidates, q) {
                                    if (q.isEmpty()) {
                                        candidates
                                    } else {
                                        candidates.filter {
                                            it.name.contains(q, ignoreCase = true) ||
                                                it.currency.value.contains(q, ignoreCase = true)
                                        }
                                    }
                                }
                                QuickEntryDropdownPanel(
                                    query = selectorQuery,
                                    onQueryChange = { selectorQuery = it },
                                    searchPlaceholder = "Buscar cuenta destino",
                                    searchContentDescription = "Buscar cuenta destino",
                                    emptyText = "Sin cuentas destino coincidentes",
                                    isEmpty = filteredDest.isEmpty(),
                                ) {
                                    filteredDest.forEach { acc ->
                                        QuickEntryDropdownOptionRow(
                                            title = acc.name,
                                            trailingMeta = acc.currency.value,
                                            selected = acc.id == state.destinationAccountId,
                                            onClick = {
                                                onDestinationAccountSelected(acc.id)
                                                openSelector = QuickEntryInlineSelector.NONE
                                            },
                                        )
                                    }
                                }
                            }
                            QuickEntryInlineSelector.CATEGORY -> {
                                val orderedCategories = remember(kindCategories, rootCategories) {
                                    buildList {
                                        rootCategories.forEach { root ->
                                            add(root)
                                            addAll(kindCategories.filter { it.parentId == root.id })
                                        }
                                        kindCategories.filter { cat -> none { it.id == cat.id } }.forEach(::add)
                                    }
                                }
                                val q = selectorQuery.trim()
                                val filteredCategories = remember(orderedCategories, q) {
                                    if (q.isEmpty()) {
                                        orderedCategories
                                    } else {
                                        orderedCategories.filter { it.name.contains(q, ignoreCase = true) }
                                    }
                                }
                                QuickEntryDropdownPanel(
                                    query = selectorQuery,
                                    onQueryChange = { selectorQuery = it },
                                    searchPlaceholder = "Buscar categoría",
                                    searchContentDescription = "Buscar categoría",
                                    emptyText = "Sin categorías coincidentes",
                                    isEmpty = filteredCategories.isEmpty(),
                                    trailingHeaderActionLabel = "+ NUEVA",
                                    onTrailingHeaderAction = {
                                        openSelector = QuickEntryInlineSelector.NONE
                                        activeSheet = QuickEntrySheet.CategoryPicker
                                    },
                                ) {
                                    filteredCategories.forEach { cat ->
                                        val isChild = cat.parentId != null
                                        QuickEntryDropdownOptionRow(
                                            title = cat.name,
                                            leadingPrefix = if (isChild) "↳" else null,
                                            selected = cat.id == state.selectedCategoryId,
                                            indented = isChild && q.isEmpty(),
                                            onClick = {
                                                onCategorySelected(cat.id)
                                                openSelector = QuickEntryInlineSelector.NONE
                                            },
                                        )
                                    }
                                }
                            }
                            QuickEntryInlineSelector.NONE -> Unit
                        }
                    }
                }

                // Transfer details OR Split/Debt/Tags inline summary
                if (state.mode == QuickEntryMode.TRANSFER) {
                    val srcAcc = state.accounts.firstOrNull { it.id == state.selectedAccountId }
                    val dstAcc = state.accounts.firstOrNull { it.id == state.destinationAccountId }
                    val srcCurrency = srcAcc?.currency?.value ?: state.currencyCode
                    val dstCurrency = dstAcc?.currency?.value ?: srcCurrency
                    val isCrossCurrency = srcCurrency != dstCurrency
                    val sentDec = runCatching { BigDecimal.parseString(state.rawAmount) }.getOrNull()
                    val recDec = state.transferReceivedRaw.trim().takeIf { it.isNotEmpty() }
                        ?.let { runCatching { BigDecimal.parseString(it) }.getOrNull() }
                    val feeDec = state.transferFeeRaw.trim().takeIf { it.isNotEmpty() }
                        ?.let { runCatching { BigDecimal.parseString(it) }.getOrNull() }

                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                BasicText(
                                    text = "RECIBIDO ($dstCurrency)",
                                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                                )
                                BasicTextField(
                                    value = state.transferReceivedRaw,
                                    onValueChange = onTransferReceivedChanged,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    cursorBrush = SolidColor(colors.primary),
                                    textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(NoMoneyTheme.shapes.formCard)
                                        .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                                    decorationBox = { inner ->
                                        if (state.transferReceivedRaw.isEmpty()) {
                                            BasicText(
                                                text = if (isCrossCurrency) "Monto en $dstCurrency" else "Igual al enviado",
                                                style = typography.caption.copy(color = colors.onSurface3),
                                            )
                                        }
                                        inner()
                                    },
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                BasicText(
                                    text = "COMISIÓN ($srcCurrency)",
                                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                                )
                                BasicTextField(
                                    value = state.transferFeeRaw,
                                    onValueChange = onTransferFeeChanged,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    cursorBrush = SolidColor(colors.primary),
                                    textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(NoMoneyTheme.shapes.formCard)
                                        .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                                    decorationBox = { inner ->
                                        if (state.transferFeeRaw.isEmpty()) {
                                            BasicText(
                                                text = "0.00 (opcional)",
                                                style = typography.caption.copy(color = colors.onSurface3),
                                            )
                                        }
                                        inner()
                                    },
                                )
                            }
                        }

                        if ((isCrossCurrency && sentDec != null && sentDec > BigDecimal.ZERO && recDec != null && recDec > BigDecimal.ZERO) ||
                            (feeDec != null && feeDec > BigDecimal.ZERO && sentDec != null && sentDec > BigDecimal.ZERO)
                        ) {
                            val summary = buildString {
                                if (isCrossCurrency && sentDec != null && recDec != null && recDec > BigDecimal.ZERO) {
                                    val implied = sentDec.divide(
                                        recDec,
                                        DecimalMode(decimalPrecision = 8, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO),
                                    ).roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
                                    append("TASA DEDUCIDA: 1 $dstCurrency = ${implied.toPlainString()} $srcCurrency")
                                }
                                if (feeDec != null && feeDec > BigDecimal.ZERO && sentDec != null) {
                                    if (isNotEmpty()) append(" · ")
                                    append("TOTAL DEBITADO: ${(sentDec + feeDec).toPlainString()} $srcCurrency")
                                }
                            }
                            BasicText(
                                text = summary,
                                style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.primary),
                            )
                        }
                    }
                } else {
                    if (state.splitAllocations.size >= 2) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(NoMoneyTheme.shapes.formCard)
                                .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                                .clickable { activeSheet = QuickEntrySheet.SplitPicker }
                                .padding(horizontal = spacing.lg, vertical = spacing.md),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = "DIVIDIDO (${state.splitAllocations.size} CATEGORÍAS)",
                                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                )
                                BasicText(
                                    text = "EDITAR DIVISIÓN",
                                    style = typography.monoLabel.copy(color = colors.primary),
                                )
                            }
                            state.splitAllocations.forEach { slice ->
                                val catName = kindCategories.firstOrNull { it.id == slice.categoryId }?.name ?: "Categoría"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    BasicText(text = catName, style = typography.body.copy(color = colors.onSurface))
                                    BasicText(
                                        text = "${currencySymbolFor(state.currencyCode)} ${slice.rawAmount}",
                                        style = typography.bodyStrong.copy(color = colors.onSurface),
                                    )
                                }
                            }
                        }
                    }

                    // Active Debt / Tags inline summary pills
                    if (state.debtEnabled || state.tags.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            if (state.debtEnabled) {
                                val dirLabel = if (state.debtDirection == DebtDirection.OWED_TO_ME) "ME DEBE" else "DEBO A"
                                GrayDotChip(
                                    label = "$dirLabel · ${state.debtCounterparty.ifBlank { "—" }}",
                                    selected = true,
                                    onClick = { activeSheet = QuickEntrySheet.DebtPicker },
                                )
                            }
                            state.tags.forEach { tag ->
                                GrayDotChip(
                                    label = "#$tag ×",
                                    selected = true,
                                    onClick = { onRemoveTag(tag) },
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = state.suggestedCategoryIds.isNotEmpty() && state.mode != QuickEntryMode.TRANSFER,
                    enter = expandVertically(tween(motion.standard, easing = motion.enter)) + fadeIn(tween(motion.quick)),
                    exit = shrinkVertically(tween(motion.quick, easing = motion.exit)) + fadeOut(tween(motion.quick)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        BasicText("SUGERIDAS · HISTORIAL", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                        state.suggestedCategoryIds.mapNotNull { id -> kindCategories.firstOrNull { it.id == id } }.forEach { cat ->
                            GrayDotChip(label = cat.name, selected = cat.id == state.selectedCategoryId,
                                onClick = { onCategorySelected(cat.id) })
                        }
                    }
                }

                // Inline expandable Note field
                AnimatedVisibility(
                    visible = state.showNoteInput,
                    enter = expandVertically(tween(motion.standard, easing = motion.enter)) +
                        fadeIn(tween(motion.quick, easing = motion.enter)),
                    exit = shrinkVertically(tween(motion.quick, easing = motion.exit)) +
                        fadeOut(tween(motion.quick, easing = motion.exit)),
                ) {
                    BasicTextField(
                        value = state.note,
                        onValueChange = onNoteChanged,
                        singleLine = true,
                        cursorBrush = SolidColor(colors.primary),
                        textStyle = typography.body.copy(color = colors.onSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        decorationBox = { inner ->
                            if (state.note.isEmpty()) {
                                BasicText(
                                    text = "Agregar nota o descripción",
                                    style = typography.body.copy(color = colors.onSurface3),
                                )
                            }
                            inner()
                        },
                    )
                }

                if (state.errorMessage != null) {
                    BasicText(
                        text = state.errorMessage.uppercase(),
                        style = typography.monoLabel.copy(color = semanticColors.expense.fg),
                    )
                }
                }
            }

            // Compact Horizontal Action Chips Bar directly above keypad (Hoy | Categoría | Tasa | Nota | Plantilla)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                ActionToolbarChip(
                    icon = PhosphorIcons.Regular.Calendar,
                    label = dateChipLabel,
                    highlighted = state.selectedDate != null || state.selectedHour != null,
                    onClick = { activeSheet = QuickEntrySheet.DateTimePicker },
                )
                if (state.mode != QuickEntryMode.TRANSFER) {
                    ActionToolbarChip(
                        icon = PhosphorIcons.Regular.TreeStructure,
                        label = if (state.splitAllocations.size >= 2) "Dividir (${state.splitAllocations.size})" else "Dividir",
                        highlighted = state.splitAllocations.size >= 2,
                        onClick = { activeSheet = QuickEntrySheet.SplitPicker },
                    )
                    ActionToolbarChip(
                        icon = PhosphorIcons.Regular.Wallet,
                        label = if (state.debtEnabled) {
                            if (state.debtDirection == DebtDirection.OWED_TO_ME) "Me deben" else "Debo"
                        } else {
                            "Deuda"
                        },
                        highlighted = state.debtEnabled,
                        onClick = { activeSheet = QuickEntrySheet.DebtPicker },
                    )
                    ActionToolbarChip(
                        icon = PhosphorIcons.Regular.Tag,
                        label = if (state.tags.isNotEmpty()) "Etiquetas (${state.tags.size})" else "Etiquetas",
                        highlighted = state.tags.isNotEmpty(),
                        onClick = { activeSheet = QuickEntrySheet.TagsPicker },
                    )
                }
                if (state.currencyCode == "VES") {
                    ActionToolbarChip(
                        icon = PhosphorIcons.Regular.Lightning,
                        label = "Tasa ${state.rateSource.label}",
                        highlighted = state.rateSource == QuickEntryRateSource.USDT,
                        onClick = onToggleRateSource,
                    )
                }
                ActionToolbarChip(
                    icon = PhosphorIcons.Regular.NotePencil,
                    label = if (state.note.isNotBlank()) "Nota ✓" else "Nota",
                    highlighted = state.showNoteInput || state.note.isNotBlank(),
                    onClick = onToggleNote,
                )
                if (templates.isNotEmpty() && state.mode == QuickEntryMode.EXPENSE) {
                    ActionToolbarChip(
                        icon = PhosphorIcons.Regular.Lightning,
                        label = "Plantillas",
                        highlighted = false,
                        onClick = { activeSheet = QuickEntrySheet.Templates },
                    )
                }
            }

            // Unified 1-2-3 Top Keypad with right-side thumb action column (C, ⌫, ✓ Confirmar)
            val confirmBg = if (state.mode == QuickEntryMode.EXPENSE) colors.primary else colors.surface3
            val confirmFg = if (state.mode == QuickEntryMode.EXPENSE) onColorFor(colors.primary) else colors.onSurface

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                // Left 3 columns: 1-2-3 / 4-5-6 / 7-8-9 / .-0-00
                Column(
                    modifier = Modifier.weight(3f),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    val digitRows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf(".", "0", "00"),
                    )
                    digitRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            row.forEach { key ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(keypadHeight)
                                        .clip(NoMoneyTheme.shapes.pill)
                                        .then(style.surfaceModifier(NoMoneyTheme.shapes.pill, SurfaceRole.Card))
                                        .clickable { onKeyPressed(key) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = key,
                                        style = typography.bodyStrong.copy(fontSize = keypadFontSize, color = colors.onSurface),
                                    )
                                }
                            }
                        }
                    }
                }

                // Right column: C | ⌫ | ✓ Confirm (tall pill spanning 2 rows)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(keypadHeight)
                            .clip(NoMoneyTheme.shapes.pill)
                            .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                            .clickable { onKeyPressed("C") },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "C",
                            style = typography.bodyStrong.copy(fontSize = keypadFontSize, color = colors.primary),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(keypadHeight)
                            .clip(NoMoneyTheme.shapes.pill)
                            .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                            .clickable { onKeyPressed("del") },
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.Backspace,
                            contentDescription = "Borrar",
                            tint = colors.onSurface,
                            size = 20.dp,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(NoMoneyTheme.shapes.card)
                            .background(confirmBg, NoMoneyTheme.shapes.card)
                            .clickable(enabled = !state.isSaving, onClick = onSave),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.Check,
                            contentDescription = "Guardar movimiento",
                            tint = confirmFg,
                            size = 26.dp,
                        )
                    }
                }
            }
        }

        // Sheet 1: Mode Picker
        NoMoneyBottomSheet(
            visible = activeSheet == QuickEntrySheet.ModePicker,
            onDismiss = { activeSheet = QuickEntrySheet.None },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                BasicText(text = "Tipo de movimiento", style = typography.title.copy(color = colors.onSurface))
                QuickEntryMode.entries.forEach { mode ->
                    val active = state.mode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(NoMoneyTheme.shapes.formCard)
                            .background(if (active) colors.surface3.copy(alpha = 0.65f) else colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                            .clickable {
                                onModeSelected(mode)
                                activeSheet = QuickEntrySheet.None
                            }
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(text = mode.label, style = typography.bodyStrong.copy(color = colors.onSurface))
                        if (active) {
                            Box(modifier = Modifier.size(8.dp).background(colors.primary, CircleShape))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(spacing.lg))
            }
        }

        // Sheet 2: Category Picker with Search + Inline "+" Create
        NoMoneyBottomSheet(
            visible = activeSheet == QuickEntrySheet.CategoryPicker,
            onDismiss = { activeSheet = QuickEntrySheet.None },
        ) {
            CategorySearchAndCreateSheet(
                categories = kindCategories,
                selectedId = state.selectedCategoryId,
                onSelect = { catId ->
                    onCategorySelected(catId)
                    activeSheet = QuickEntrySheet.None
                },
                onCreate = { name, parentId, onResult ->
                    onCreateInlineCategory(name, parentId) { err ->
                        onResult(err)
                        if (err == null) activeSheet = QuickEntrySheet.None
                    }
                },
            )
        }

        // Sheet 3: Chained Date -> Time Picker
        NoMoneyBottomSheet(
            visible = activeSheet == QuickEntrySheet.DateTimePicker,
            onDismiss = { activeSheet = QuickEntrySheet.None },
        ) {
            ChainedDateTimeSheet(
                initialDate = state.selectedDate,
                initialHour = state.selectedHour,
                initialMinute = state.selectedMinute,
                onConfirm = { date, hour, minute ->
                    onDateTimeConfirmed(date, hour, minute)
                    activeSheet = QuickEntrySheet.None
                },
            )
        }

        // Sheet 4: Quick Templates
        NoMoneyBottomSheet(
            visible = activeSheet == QuickEntrySheet.Templates,
            onDismiss = { activeSheet = QuickEntrySheet.None },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl, vertical = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                BasicText(text = "Plantillas frecuentes", style = typography.title.copy(color = colors.onSurface))
                templates.forEach { tpl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(NoMoneyTheme.shapes.formCard)
                            .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                            .clickable {
                                onApplyTemplate(tpl)
                                activeSheet = QuickEntrySheet.None
                            }
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(text = tpl.title, style = typography.bodyStrong.copy(color = colors.onSurface))
                            BasicText(
                                text = "${tpl.categoryName.uppercase()} · ${tpl.currency}",
                                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                            )
                        }
                        BasicText(
                            text = "${currencySymbolFor(tpl.currency)} ${tpl.amount}",
                            style = typography.bodyStrong.copy(color = colors.onSurface),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(spacing.lg))
            }
        }

        // Sheet 5: Tags Picker
        NoMoneyBottomSheet(
            visible = activeSheet == QuickEntrySheet.TagsPicker,
            onDismiss = { activeSheet = QuickEntrySheet.None },
        ) {
            TagsPickerSheet(
                activeTags = state.tags,
                existingTags = state.existingTags,
                onAddTag = onAddTag,
                onRemoveTag = onRemoveTag,
                onDone = { activeSheet = QuickEntrySheet.None },
            )
        }

        // Sheet 6: Debt Mode Picker
        NoMoneyBottomSheet(
            visible = activeSheet == QuickEntrySheet.DebtPicker,
            onDismiss = { activeSheet = QuickEntrySheet.None },
        ) {
            DebtPickerSheet(
                initialEnabled = state.debtEnabled,
                initialDirection = state.debtDirection,
                initialCounterparty = state.debtCounterparty,
                onConfirm = { enabled, dir, counterparty ->
                    onSetDebt(enabled, dir, counterparty)
                    activeSheet = QuickEntrySheet.None
                },
            )
        }

        // Sheet 7: Split Categories Picker
        NoMoneyBottomSheet(
            visible = activeSheet == QuickEntrySheet.SplitPicker,
            onDismiss = { activeSheet = QuickEntrySheet.None },
        ) {
            SplitCategoriesSheet(
                totalAmountRaw = state.rawAmount,
                currencyCode = state.currencyCode,
                categories = kindCategories,
                initialDrafts = state.splitAllocations,
                onConfirm = { drafts ->
                    onSetSplitAllocations(drafts)
                    activeSheet = QuickEntrySheet.None
                },
                onClear = {
                    onSetSplitAllocations(emptyList())
                    activeSheet = QuickEntrySheet.None
                },
            )
        }
    }
}

@Composable
private fun QuickEntrySelectorToggle(
    label: String,
    value: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val style = LocalSurfaceStyle.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(
            durationMillis = motion.quick,
            easing = if (expanded) motion.enter else motion.exit,
        ),
        label = "selectorChevron",
    )

    Row(
        modifier = modifier
            .clip(NoMoneyTheme.shapes.formCard)
            .then(
                style.surfaceModifier(
                    NoMoneyTheme.shapes.formCard,
                    if (expanded) SurfaceRole.Selection else SurfaceRole.Card,
                ),
            )
            .clickable(role = Role.DropdownList, onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                if (expanded) {
                    Box(modifier = Modifier.size(spacing.xs).background(colors.primary, CircleShape))
                }
                BasicText(
                    text = label,
                    style = typography.monoLabel.copy(
                        color = if (expanded) colors.primary else colors.onSurfaceVariant,
                    ),
                    maxLines = 1,
                )
            }
            BasicText(
                text = value,
                style = typography.bodyStrong.copy(color = colors.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NoMoneyIcon(
            icon = PhosphorIcons.Regular.CaretDown,
            contentDescription = null,
            tint = if (expanded) colors.primary else colors.onSurfaceVariant,
            size = spacing.lg,
            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
        )
    }
}

/** Max height for inline QuickEntry dropdown panels so the keypad stays reachable. */
private val quickEntryDropdownMaxHeight: Dp = 220.dp

@Composable
private fun QuickEntryDropdownPanel(
    query: String,
    onQueryChange: (String) -> Unit,
    searchPlaceholder: String,
    searchContentDescription: String,
    emptyText: String,
    isEmpty: Boolean,
    trailingHeaderActionLabel: String? = null,
    onTrailingHeaderAction: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoMoneyTheme.shapes.formCard)
            .then(style.surfaceModifier(NoMoneyTheme.shapes.formCard, SurfaceRole.Card))
            .padding(spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .background(colors.surfaceVariant, NoMoneyTheme.shapes.pill)
                    .padding(horizontal = spacing.md, vertical = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.MagnifyingGlass,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    size = spacing.lg,
                )
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    cursorBrush = SolidColor(colors.primary),
                    textStyle = typography.body.copy(color = colors.onSurface),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = searchContentDescription },
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            BasicText(
                                text = searchPlaceholder,
                                style = typography.body.copy(color = colors.onSurface3),
                            )
                        }
                        inner()
                    },
                )
            }
            if (trailingHeaderActionLabel != null && onTrailingHeaderAction != null) {
                BasicText(
                    text = trailingHeaderActionLabel,
                    modifier = Modifier
                        .clickable(onClick = onTrailingHeaderAction)
                        .padding(horizontal = spacing.xs, vertical = spacing.xs),
                    style = typography.monoLabel.copy(color = colors.primary),
                )
            }
        }

        NothingDottedHorizontalDivider()

        if (isEmpty) {
            BasicText(
                text = emptyText,
                modifier = Modifier.padding(vertical = spacing.sm),
                style = typography.caption.copy(color = colors.onSurfaceVariant),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = quickEntryDropdownMaxHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun QuickEntryDropdownOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingPrefix: String? = null,
    trailingMeta: String? = null,
    indented: Boolean = false,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) spacing.md else 0.dp)
            .clip(NoMoneyTheme.shapes.pill)
            .background(if (selected) colors.surface3 else colors.surface, NoMoneyTheme.shapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingPrefix != null) {
                BasicText(
                    text = leadingPrefix,
                    style = typography.caption.copy(color = colors.onSurfaceVariant),
                )
            }
            BasicText(
                text = title,
                style = typography.bodyStrong.copy(
                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (trailingMeta != null) {
                BasicText(
                    text = trailingMeta,
                    style = typography.monoLabel.copy(color = colors.onSurface3),
                )
            }
            if (selected) {
                Box(modifier = Modifier.size(spacing.sm).background(colors.primary, CircleShape))
            }
        }
    }
}

@Composable
private fun ActionToolbarChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = Modifier
            .clip(NoMoneyTheme.shapes.pill)
            .background(if (highlighted) colors.surface3.copy(alpha = 0.70f) else colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoMoneyIcon(
            icon = icon,
            contentDescription = null,
            tint = if (highlighted) colors.primary else colors.onSurfaceVariant,
            size = 14.dp,
        )
        BasicText(
            text = label,
            style = typography.caption.copy(color = if (highlighted) colors.onSurface else colors.onSurfaceVariant),
            maxLines = 1,
        )
    }
}

@Composable
private fun CategorySearchAndCreateSheet(
    categories: List<Category>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onCreate: (name: String, parentId: String?, onResult: (String?) -> Unit) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var query by rememberSaveable { mutableStateOf("") }
    var creatingInline by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var newParentId by rememberSaveable { mutableStateOf<String?>(null) }
    var createError by remember { mutableStateOf<String?>(null) }

    val roots = remember(categories) { categories.filter { it.parentId == null } }
    val filtered = remember(categories, query) {
        val q = query.trim()
        if (q.isEmpty()) categories else categories.filter { it.name.contains(q, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = if (creatingInline) "Nueva categoría" else "Categorías",
                style = typography.title.copy(color = colors.onSurface),
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (creatingInline) colors.surface3 else colors.primary, CircleShape)
                    .clickable {
                        creatingInline = !creatingInline
                        createError = null
                    },
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = if (creatingInline) PhosphorIcons.Regular.X else PhosphorIcons.Regular.Plus,
                    contentDescription = "Crear categoría",
                    tint = if (creatingInline) colors.onSurface else onColorFor(colors.primary),
                    size = 16.dp,
                )
            }
        }

        if (creatingInline) {
            BasicTextField(
                value = newName,
                onValueChange = {
                    newName = it
                    createError = null
                },
                singleLine = true,
                cursorBrush = SolidColor(colors.primary),
                textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                decorationBox = { inner ->
                    if (newName.isEmpty()) {
                        BasicText(text = "Nombre de la categoría", style = typography.body.copy(color = colors.onSurface3))
                    }
                    inner()
                },
            )

            BasicText(text = "PADRE (OPCIONAL)", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                GrayDotChip(label = "Raíz", selected = newParentId == null, onClick = { newParentId = null })
                roots.forEach { root ->
                    GrayDotChip(label = root.name, selected = newParentId == root.id, onClick = { newParentId = root.id })
                }
            }

            if (createError != null) {
                BasicText(
                    text = createError.orEmpty().uppercase(),
                    style = typography.monoLabel.copy(color = semanticColors.expense.fg),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(colors.primary, NoMoneyTheme.shapes.pill)
                    .clickable {
                        onCreate(newName, newParentId) { err ->
                            createError = err
                            if (err == null) {
                                newName = ""
                                newParentId = null
                                creatingInline = false
                            }
                        }
                    }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "CREAR Y SELECCIONAR",
                    style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
                )
            }
        } else {
            // Search box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.MagnifyingGlass,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    size = 16.dp,
                )
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(colors.primary),
                    textStyle = typography.body.copy(color = colors.onSurface),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            BasicText(text = "Buscar categoría", style = typography.body.copy(color = colors.onSurface3))
                        }
                        inner()
                    },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                filtered.forEach { cat ->
                    val active = cat.id == selectedId
                    val parentName = cat.parentId?.let { pid -> categories.firstOrNull { it.id == pid }?.name }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(NoMoneyTheme.shapes.formCard)
                            .background(if (active) colors.surface3.copy(alpha = 0.65f) else colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                            .clickable { onSelect(cat.id) }
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                text = if (parentName != null) "↳ ${cat.name}" else cat.name,
                                style = typography.bodyStrong.copy(color = colors.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (parentName != null) {
                                BasicText(
                                    text = parentName.uppercase(),
                                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                )
                            }
                        }
                        if (active) {
                            Box(modifier = Modifier.size(8.dp).background(colors.primary, CircleShape))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.lg))
    }
}

@Composable
private fun ChainedDateTimeSheet(
    initialDate: LocalDate?,
    initialHour: Int?,
    initialMinute: Int?,
    onConfirm: (date: LocalDate, hour: Int?, minute: Int?) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    val nowLocal = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }
    var step by rememberSaveable { mutableIntStateOf(0) } // 0 = Date, 1 = Time
    var dateText by rememberSaveable { mutableStateOf((initialDate ?: nowLocal.date).toString()) }
    val date = LocalDate.parse(dateText)
    val openDatePicker = rememberDatePickerLauncher(date) { dateText = it.toString() }
    var hour by rememberSaveable { mutableIntStateOf(initialHour ?: nowLocal.hour) }
    var minute by rememberSaveable { mutableIntStateOf(initialMinute ?: nowLocal.minute) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(
            text = if (step == 0) "Fecha del movimiento" else "Hora del movimiento",
            style = typography.title.copy(color = colors.onSurface),
        )

        if (step == 0) {
            OutlinedButton(
                label = "Elegir fecha · $date",
                onClick = openDatePicker,
                modifier = Modifier.fillMaxWidth(),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(colors.primary, NoMoneyTheme.shapes.pill)
                    .clickable { step = 1 }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "SIGUIENTE · ELEGIR HORA",
                    style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
                )
            }
        } else {
            // Step 2: Time picker (clean hour/minute steppers)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimeStepperColumn(
                    label = "HORA",
                    value = hour.toString().padStart(2, '0'),
                    onMinus = { hour = (hour + 23) % 24 },
                    onPlus = { hour = (hour + 1) % 24 },
                )
                BasicText(
                    text = ":",
                    style = typography.display.copy(fontSize = 32.sp, color = colors.onSurface),
                )
                TimeStepperColumn(
                    label = "MIN",
                    value = minute.toString().padStart(2, '0'),
                    onMinus = { minute = (minute + 55) % 60 },
                    onPlus = { minute = (minute + 5) % 60 },
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(NoMoneyTheme.shapes.pill)
                        .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                        .clickable { step = 0 }
                        .padding(vertical = spacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(text = "VOLVER", style = typography.monoLabel.copy(color = colors.onSurface))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(NoMoneyTheme.shapes.pill)
                        .background(colors.primary, NoMoneyTheme.shapes.pill)
                        .clickable { onConfirm(date, hour, minute) }
                        .padding(vertical = spacing.md),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "CONFIRMAR",
                        style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.lg))
    }
}

@Composable
private fun TimeStepperColumn(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        BasicText(text = label, style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant, CircleShape)
                    .clickable(onClick = onMinus),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(text = "−", style = typography.bodyStrong.copy(color = colors.onSurface))
            }
            BasicText(
                text = value,
                style = typography.display.copy(fontSize = 30.sp, color = colors.onSurface),
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant, CircleShape)
                    .clickable(onClick = onPlus),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(text = "+", style = typography.bodyStrong.copy(color = colors.onSurface))
            }
        }
    }
}

@Composable
private fun GrayDotChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = Modifier
            .clip(NoMoneyTheme.shapes.pill)
            .background(if (selected) colors.surface3 else colors.surface, NoMoneyTheme.shapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Box(modifier = Modifier.size(5.dp).background(colors.primary, CircleShape))
        }
        BasicText(
            text = label,
            style = typography.caption.copy(color = if (selected) colors.onSurface else colors.onSurfaceVariant),
            maxLines = 1,
        )
    }
}

private fun currencySymbolFor(code: String): String = when (code) {
    "VES" -> "Bs."
    "USDT" -> "₮"
    "EUR" -> "€"
    else -> "$"
}

private fun rateHintText(state: QuickEntryUiState, accountName: String?): String {
    val amount = runCatching { BigDecimal.parseString(state.rawAmount) }.getOrNull() ?: BigDecimal.ZERO
    return when {
        state.currencyCode == "VES" -> {
            val chosenRate = if (state.rateSource == QuickEntryRateSource.USDT) {
                state.usdtRate ?: state.bcvUsdRate
            } else {
                state.bcvUsdRate
            }
            if (chosenRate != null && chosenRate > BigDecimal.ZERO) {
                val eq = amount.divide(chosenRate, hintCalcMode).formatHint()
                "TASA ${state.rateSource.label} ${chosenRate.formatHint()} · ≈ $ $eq"
            } else {
                "CUENTA ACTIVA: ${(accountName ?: "—").uppercase()}"
            }
        }
        state.currencyCode == "USDT" && state.usdtRate != null && state.usdtRate > BigDecimal.ZERO -> {
            val eq = (amount * state.usdtRate).formatHint()
            "BINANCE P2P ${state.usdtRate.formatHint()} · ≈ Bs. $eq"
        }
        else -> "CUENTA ACTIVA: ${(accountName ?: "—").uppercase()}"
    }
}

private fun BigDecimal.formatHint(): String {
    val rounded = roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
    val plain = rounded.toPlainString()
    val dot = plain.indexOf('.')
    return when {
        dot < 0 -> "$plain.00"
        plain.length - dot - 1 == 1 -> "${plain}0"
        plain.length - dot - 1 > 2 -> plain.substring(0, dot + 3)
        else -> plain
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsPickerSheet(
    activeTags: List<String>,
    existingTags: List<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    onDone: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var tagInput by rememberSaveable { mutableStateOf("") }
    val defaultSuggestions = listOf("fijo", "trabajo", "compartido", "viaje", "reembolsable", "emergencia")
    val filterQuery = tagInput.trim().lowercase()
    val filteredExisting = existingTags.filter { filterQuery.isEmpty() || it.lowercase().contains(filterQuery) }
    val filteredDefaults = defaultSuggestions
        .filter { sug -> existingTags.none { it.equals(sug, ignoreCase = true) } }
        .filter { filterQuery.isEmpty() || it.lowercase().contains(filterQuery) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Etiquetas", style = typography.title.copy(color = colors.onSurface))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = tagInput,
                onValueChange = { tagInput = it },
                singleLine = true,
                cursorBrush = SolidColor(colors.primary),
                textStyle = typography.body.copy(color = colors.onSurface),
                modifier = Modifier
                    .weight(1f)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                decorationBox = { inner ->
                    if (tagInput.isEmpty()) {
                        BasicText(text = "Nueva etiqueta...", style = typography.body.copy(color = colors.onSurface3))
                    }
                    inner()
                },
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.primary, CircleShape)
                    .clickable {
                        if (tagInput.isNotBlank()) {
                            onAddTag(tagInput)
                            tagInput = ""
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.Plus,
                    contentDescription = "Agregar etiqueta",
                    tint = onColorFor(colors.primary),
                    size = 18.dp,
                )
            }
        }

        if (activeTags.isNotEmpty()) {
            BasicText(text = "ACTIVAS (TOCA PARA QUITAR)", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                activeTags.forEach { tag ->
                    GrayDotChip(label = "#$tag ×", selected = true, onClick = { onRemoveTag(tag) })
                }
            }
        }

        if (filteredExisting.isNotEmpty()) {
            BasicText(text = "TUS ETIQUETAS", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                filteredExisting.forEach { tag ->
                    val selected = tag in activeTags
                    GrayDotChip(
                        label = "#$tag",
                        selected = selected,
                        onClick = { if (selected) onRemoveTag(tag) else onAddTag(tag) },
                    )
                }
            }
        }

        if (filteredDefaults.isNotEmpty()) {
            BasicText(text = "SUGERIDAS", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                filteredDefaults.forEach { sug ->
                    val selected = sug in activeTags
                    GrayDotChip(
                        label = "#$sug",
                        selected = selected,
                        onClick = { if (selected) onRemoveTag(sug) else onAddTag(sug) },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.pill)
                .background(colors.surface3, NoMoneyTheme.shapes.pill)
                .clickable(onClick = onDone)
                .padding(vertical = spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(text = "LISTO", style = typography.monoLabel.copy(color = colors.onSurface))
        }
        Spacer(modifier = Modifier.height(spacing.lg))
    }
}

@Composable
private fun DebtPickerSheet(
    initialEnabled: Boolean,
    initialDirection: DebtDirection,
    initialCounterparty: String,
    onConfirm: (enabled: Boolean, direction: DebtDirection, counterparty: String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var enabled by remember(initialEnabled) { mutableStateOf(initialEnabled) }
    var direction by remember(initialDirection) { mutableStateOf(initialDirection) }
    var counterparty by remember(initialCounterparty) { mutableStateOf(initialCounterparty) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Modo deuda / préstamo", style = typography.title.copy(color = colors.onSurface))

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            GrayDotChip(
                label = "Sin deuda",
                selected = !enabled,
                onClick = { enabled = false },
            )
            GrayDotChip(
                label = "Me deben",
                selected = enabled && direction == DebtDirection.OWED_TO_ME,
                onClick = {
                    enabled = true
                    direction = DebtDirection.OWED_TO_ME
                },
            )
            GrayDotChip(
                label = "Debo",
                selected = enabled && direction == DebtDirection.OWE,
                onClick = {
                    enabled = true
                    direction = DebtDirection.OWE
                },
            )
        }

        if (enabled) {
            BasicText(
                text = if (direction == DebtDirection.OWED_TO_ME) "¿QUIÉN TE DEBE?" else "¿A QUIÉN LE DEBES?",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            BasicTextField(
                value = counterparty,
                onValueChange = { counterparty = it },
                singleLine = true,
                cursorBrush = SolidColor(colors.primary),
                textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                decorationBox = { inner ->
                    if (counterparty.isEmpty()) {
                        BasicText(text = "Ej. María, Carlos, Oficina", style = typography.body.copy(color = colors.onSurface3))
                    }
                    inner()
                },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.pill)
                .background(colors.primary, NoMoneyTheme.shapes.pill)
                .clickable { onConfirm(enabled, direction, counterparty) }
                .padding(vertical = spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = if (enabled) "APLICAR DEUDA" else "QUITAR DEUDA",
                style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
            )
        }
        Spacer(modifier = Modifier.height(spacing.lg))
    }
}

@Composable
private fun SplitCategoriesSheet(
    totalAmountRaw: String,
    currencyCode: String,
    categories: List<Category>,
    initialDrafts: List<QuickEntrySplitDraft>,
    onConfirm: (List<QuickEntrySplitDraft>) -> Unit,
    onClear: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    val totalAmount = runCatching { BigDecimal.parseString(totalAmountRaw) }.getOrNull() ?: BigDecimal.ZERO
    val symbol = currencySymbolFor(currencyCode)

    var drafts by remember(initialDrafts, categories) {
        mutableStateOf(
            if (initialDrafts.size >= 2) {
                initialDrafts
            } else {
                val first = categories.getOrNull(0)?.id.orEmpty()
                val second = categories.getOrNull(1)?.id ?: first
                val half = if (totalAmount > BigDecimal.ZERO) {
                    totalAmount.divide(BigDecimal.fromInt(2), hintCalcMode)
                        .roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
                } else {
                    BigDecimal.ZERO
                }
                val rem = if (totalAmount > BigDecimal.ZERO) totalAmount - half else BigDecimal.ZERO
                listOf(
                    QuickEntrySplitDraft(first, if (half > BigDecimal.ZERO) half.toPlainString() else ""),
                    QuickEntrySplitDraft(second, if (rem > BigDecimal.ZERO) rem.toPlainString() else ""),
                )
            },
        )
    }

    val allocated = drafts.fold(BigDecimal.ZERO) { acc, item ->
        val amt = runCatching { BigDecimal.parseString(item.rawAmount.trim().replace(',', '.')) }.getOrNull() ?: BigDecimal.ZERO
        acc + amt
    }
    val remaining = totalAmount - allocated
    val isExact = totalAmount > BigDecimal.ZERO && remaining.compareTo(BigDecimal.ZERO) == 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text = "Dividir en categorías", style = typography.title.copy(color = colors.onSurface))
            if (initialDrafts.isNotEmpty()) {
                BasicText(
                    text = "QUITAR DIVISIÓN",
                    modifier = Modifier.clickable(onClick = onClear),
                    style = typography.monoLabel.copy(color = semanticColors.expense.fg),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.formCard)
                .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                BasicText(text = "TOTAL", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                BasicText(text = "$symbol ${totalAmount.formatHint()}", style = typography.bodyStrong.copy(color = colors.onSurface))
            }
            Column(horizontalAlignment = Alignment.End) {
                BasicText(text = "RESTANTE", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                BasicText(
                    text = "$symbol ${remaining.formatHint()}",
                    style = typography.bodyStrong.copy(
                        color = if (isExact) semanticColors.income.fg else semanticColors.expense.fg,
                    ),
                )
            }
        }

        drafts.forEachIndexed { idx, draft ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.formCard)
                    .background(colors.surfaceVariant.copy(alpha = 0.40f), NoMoneyTheme.shapes.formCard)
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(text = "PARTE ${idx + 1}", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                    if (drafts.size > 2) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.Trash,
                            contentDescription = "Quitar parte",
                            tint = semanticColors.expense.fg,
                            size = 15.dp,
                            modifier = Modifier.clickable {
                                drafts = drafts.filterIndexed { i, _ -> i != idx }
                            },
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    categories.forEach { cat ->
                        GrayDotChip(
                            label = cat.name,
                            selected = cat.id == draft.categoryId,
                            onClick = {
                                drafts = drafts.mapIndexed { i, d -> if (i == idx) d.copy(categoryId = cat.id) else d }
                            },
                        )
                    }
                }
                BasicTextField(
                    value = draft.rawAmount,
                    onValueChange = { value ->
                        val clean = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                        drafts = drafts.mapIndexed { i, d -> if (i == idx) d.copy(rawAmount = clean) else d }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    cursorBrush = SolidColor(colors.primary),
                    textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface, NoMoneyTheme.shapes.formCard)
                        .padding(horizontal = spacing.md, vertical = spacing.sm),
                    decorationBox = { inner ->
                        if (draft.rawAmount.isEmpty()) {
                            BasicText(text = "0.00", style = typography.body.copy(color = colors.onSurface3))
                        }
                        inner()
                    },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                    .clickable {
                        val nextCat = categories.getOrNull(drafts.size % categories.size.coerceAtLeast(1))?.id.orEmpty()
                        drafts = drafts + QuickEntrySplitDraft(nextCat, "")
                    }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(text = "+ AGREGAR", style = typography.monoLabel.copy(color = colors.onSurface))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
                    .clickable {
                        if (totalAmount > BigDecimal.ZERO && drafts.isNotEmpty()) {
                            val count = drafts.size
                            val each = totalAmount.divide(BigDecimal.fromInt(count), hintCalcMode)
                                .roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
                            val lastAmt = totalAmount - (each * BigDecimal.fromInt(count - 1))
                            drafts = drafts.mapIndexed { i, d ->
                                d.copy(rawAmount = (if (i == count - 1) lastAmt else each).toPlainString())
                            }
                        }
                    }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(text = "PARTES IGUALES", style = typography.monoLabel.copy(color = colors.onSurface))
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.pill)
                .background(if (isExact) colors.primary else colors.surface3, NoMoneyTheme.shapes.pill)
                .clickable(enabled = isExact && drafts.all { it.categoryId.isNotBlank() }) {
                    onConfirm(drafts)
                }
                .padding(vertical = spacing.md),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = if (isExact) "CONFIRMAR DIVISIÓN" else "AJUSTA LOS MONTOS AL TOTAL",
                style = typography.monoLabel.copy(
                    color = if (isExact) onColorFor(colors.primary) else colors.onSurfaceVariant,
                ),
            )
        }
        Spacer(modifier = Modifier.height(spacing.lg))
    }
}
