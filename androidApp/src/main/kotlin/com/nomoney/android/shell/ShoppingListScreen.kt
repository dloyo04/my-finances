package com.nomoney.android.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Trash
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.ui.button.HeaderCreatePill
import com.nomoney.ui.button.PrimaryCtaButton
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.chip.Chip
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.feedback.LocalPrivacyHidden
import com.nomoney.ui.field.NoMoneyTextField
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.AlertTone
import com.nomoney.ui.modal.NoMoneyAlertDialog
import com.nomoney.ui.modal.NoMoneyBottomSheet
import com.nomoney.ui.modal.PlatformBackHandler
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.todayIn
import kotlin.time.Clock

private val barRatioMode = DecimalMode(
    decimalPrecision = 12,
    roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
    scale = 4L,
)

/** Standard Nothing OS sub-screen circular back disc (`40dp`). */
private val shoppingHeaderDiscSize: Dp = 40.dp

/**
 * Flat Nothing OS Shopping Lists screen directly on the dot-matrix canvas:
 * - Zero nested cards (chart and list rows sit directly on the dot-matrix canvas between dotted hairlines).
 * - Zero excessive buttons (single `HeaderCreatePill("Crear")` in the header; adding items uses a clean sheet).
 */
@Composable
fun ShoppingListScreen(
    store: ShoppingListStore,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lists by store.lists.collectAsStateWithLifecycle()
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val shapes = NoMoneyTheme.shapes
    val typography = NoMoneyTheme.typography
    val feedback = LocalNoMoneyFeedback.current
    val privacyHidden = LocalPrivacyHidden.current

    var showCompleted by rememberSaveable { mutableStateOf(false) }
    var selectedListId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }

    val selectedList = lists.firstOrNull { it.id == selectedListId }
    if (selectedList != null) {
        PlatformBackHandler(enabled = true) { selectedListId = null }
        ShoppingListDetailScreen(
            list = selectedList,
            privacyHidden = privacyHidden,
            onBack = { selectedListId = null },
            onAddItem = { name, qty, price ->
                store.addItem(selectedList.id, name, qty, price)
                feedback.success("Producto agregado")
            },
            onUpdateItemPrice = { itemId, price ->
                store.updateItemPrice(selectedList.id, itemId, price)
                feedback.success(if (price.isBlank()) "Precio pendiente" else "Precio actualizado")
            },
            onToggleItem = { itemId -> store.toggleItem(selectedList.id, itemId) },
            onRemoveItem = { itemId -> store.removeItem(selectedList.id, itemId) },
            onToggleComplete = {
                val wasCompleted = selectedList.isCompleted
                store.toggleCompleteList(selectedList.id)
                feedback.success(if (wasCompleted) "Lista reactivada" else "Compra completada")
            },
            onDelete = {
                store.deleteList(selectedList.id)
                selectedListId = null
                feedback.delete("Lista eliminada")
            },
            modifier = modifier,
        )
        return
    }

    val visibleLists = remember(lists, showCompleted) {
        lists.filter { it.isCompleted == showCompleted }
    }

    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val sixMonths = remember(today) {
        val currentMonth = LocalDate(today.year, today.month, 1)
        (5 downTo 0).map { offset -> currentMonth.minus(DatePeriod(months = offset)) }
    }
    val monthlyTotals = remember(lists, sixMonths) {
        sixMonths.map { monthStart ->
            val sum = lists
                .filter { it.isCompleted }
                .filter {
                    val d = it.completedDateOrNull()
                    d != null && d.year == monthStart.year && d.month == monthStart.month
                }
                .fold(BigDecimal.ZERO) { acc, list -> acc + list.totalAmount() }
            monthStart to sum
        }
    }
    val maxMonthly = remember(monthlyTotals) {
        monthlyTotals.maxOfOrNull { it.second } ?: BigDecimal.ZERO
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            // Header: [CaretLeft] + 6dp Signal Red dot + Ndot57 "COMPRAS" + HeaderCreatePill("Crear")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .size(shoppingHeaderDiscSize)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant.copy(alpha = 0.40f))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.CaretLeft,
                            contentDescription = "Volver",
                            tint = colors.onSurface,
                            size = 18.dp,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                        BasicText(
                            text = "COMPRAS",
                            style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                        )
                    }
                }

                HeaderCreatePill(
                    label = "Crear",
                    onClick = { showCreateSheet = true },
                )
            }

            // Borderless Filter Tabs (ACTIVAS · COMPLETADAS with 4dp Signal Red active dot)
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(false to "ACTIVAS", true to "COMPLETADAS").forEach { (completedTab, label) ->
                    val active = showCompleted == completedTab
                    Column(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showCompleted = completedTab },
                            )
                            .padding(vertical = spacing.xs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        BasicText(
                            text = label,
                            style = typography.monoLabel.copy(
                                fontSize = 10.sp,
                                color = if (active) colors.onSurface else colors.onSurface3,
                            ),
                        )
                        if (active) {
                            Box(modifier = Modifier.size(4.dp).background(colors.primary, CircleShape))
                        } else {
                            Spacer(modifier = Modifier.size(4.dp))
                        }
                    }
                }
            }

            // Flat 6-month market spend bars directly on dot-matrix canvas (ZERO outer card wrapper -> zero nested boxes!)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "EGRESOS DE MERCADO",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    BasicText(
                        text = "6 MESES",
                        style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurface3),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    monthlyTotals.forEachIndexed { idx, (monthStart, total) ->
                        val isCurrentMonth = idx == monthlyTotals.lastIndex
                        val ratio = if (maxMonthly > BigDecimal.ZERO && total > BigDecimal.ZERO) {
                            total.divide(maxMonthly, barRatioMode).toStringExpanded().toFloatOrNull()
                                ?.coerceIn(0.08f, 1f) ?: 0f
                        } else {
                            0f
                        }
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .clip(shapes.formCard)
                                    .background(colors.surface.copy(alpha = 0.40f), shapes.formCard),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                if (ratio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(ratio)
                                            .clip(shapes.formCard)
                                            .background(
                                                if (isCurrentMonth) colors.primary else colors.onSurface,
                                                shapes.formCard,
                                            ),
                                    )
                                }
                            }
                            Spacer(Modifier.height(spacing.xs))
                            BasicText(
                                text = shortMonthEs(monthStart.month.number),
                                style = typography.monoLabel.copy(
                                    fontSize = 9.5.sp,
                                    color = if (isCurrentMonth) colors.onSurface else colors.onSurfaceVariant,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Flat Lists directly on dot-matrix canvas separated by dotted hairlines (zero card wrapper)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = if (showCompleted) "COMPLETADAS" else "LISTAS ACTIVAS",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    BasicText(
                        text = "${visibleLists.size.toString().padStart(2, '0')} LISTAS",
                        style = typography.monoLabel.copy(color = colors.onSurface3),
                    )
                }
                NothingDottedHorizontalDivider()

                if (visibleLists.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        BasicText(
                            text = if (showCompleted) "HISTORIAL VACÍO" else "SIN LISTAS",
                            style = typography.monoLabel.copy(color = colors.primary),
                        )
                        BasicText(
                            text = if (showCompleted) "Sin compras completadas" else "Aún no tienes listas activas",
                            style = typography.title.copy(color = colors.onSurface),
                        )
                        BasicText(
                            text = if (showCompleted) {
                                "Las listas que marques como completadas alimentarán el historial mensual."
                            } else {
                                "Usa Crear arriba a la derecha para abrir tu primera lista."
                            },
                            style = typography.body.copy(color = colors.onSurfaceVariant),
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        visibleLists.forEach { list ->
                            val total = Money(list.totalAmount(), CurrencyCode(list.currencyCode))
                            val fmt = MoneyDisplayFormatter.format(total)
                            val missingPrices = list.missingPriceCount()
                            val missingSuffix = when {
                                missingPrices == 1 -> " · FALTA 1 PRECIO"
                                missingPrices > 1 -> " · FALTAN $missingPrices PRECIOS"
                                else -> ""
                            }
                            val countLabel = when {
                                list.items.isEmpty() -> "SIN PRODUCTOS · ${list.currencyCode}"
                                list.isCompleted -> "${list.items.size} PRODUCTOS · ${list.completedDateIso.orEmpty()}$missingSuffix"
                                else -> "${list.checkedCount()}/${list.items.size} MARCADOS · ${list.currencyCode}$missingSuffix"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedListId = list.id }
                                    .padding(vertical = spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    BasicText(
                                        text = list.name,
                                        style = typography.bodyStrong.copy(color = colors.onSurface),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    BasicText(
                                        text = countLabel,
                                        style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                                        maxLines = 1,
                                    )
                                }
                                BasicText(
                                    text = if (privacyHidden) "${fmt.symbol} •••" else "${fmt.symbol} ${fmt.amount}",
                                    style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
                                )
                                NoMoneyIcon(
                                    icon = PhosphorIcons.Regular.CaretRight,
                                    contentDescription = null,
                                    tint = colors.onSurface3,
                                    size = 16.dp,
                                )
                            }
                            NothingDottedHorizontalDivider()
                        }
                    }
                }
            }

            Spacer(Modifier.height(dockClearance + spacing.xl))
        }

        // Create list bottom sheet (borderless currency tabs + single CTA)
        var newListName by rememberSaveable(showCreateSheet) { mutableStateOf("") }
        var newListCurrency by rememberSaveable(showCreateSheet) { mutableStateOf("USD") }
        NoMoneyBottomSheet(visible = showCreateSheet, onDismiss = { showCreateSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl, vertical = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                    BasicText(
                        text = "NUEVA LISTA",
                        style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
                    )
                }
                NoMoneyTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    label = "NOMBRE",
                    placeholder = "Ej. Mercado quincenal",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xl),
                ) {
                    listOf("USD", "VES", "USDT", "EUR").forEach { code ->
                        val selected = newListCurrency == code
                        Column(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { newListCurrency = code },
                                )
                                .padding(vertical = spacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            BasicText(
                                text = code,
                                style = typography.monoLabel.copy(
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
                PrimaryCtaButton(
                    label = "Crear lista",
                    onClick = {
                        val created = store.createList(newListName, newListCurrency)
                        showCreateSheet = false
                        selectedListId = created.id
                        feedback.success("Lista creada")
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(spacing.md))
            }
        }
    }
}

@Composable
private fun ShoppingListDetailScreen(
    list: ShoppingList,
    privacyHidden: Boolean,
    onBack: () -> Unit,
    onAddItem: (name: String, quantity: String, unitPrice: String) -> Unit,
    onUpdateItemPrice: (itemId: String, unitPrice: String) -> Unit,
    onToggleItem: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var showAddItemSheet by rememberSaveable(list.id) { mutableStateOf(false) }
    var confirmingDelete by rememberSaveable(list.id) { mutableStateOf(false) }
    var editingPriceItemId by rememberSaveable(list.id) { mutableStateOf<String?>(null) }
    val editingPriceItem = list.items.firstOrNull { it.id == editingPriceItemId }

    val totalMoney = Money(list.totalAmount(), CurrencyCode(list.currencyCode))
    val totalFmt = MoneyDisplayFormatter.format(totalMoney)
    val missingPrices = list.missingPriceCount()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            // Header: [CaretLeft] + 6dp red dot + Ndot57 Name + HeaderCreatePill("Agregar")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    modifier = Modifier.weight(1f).padding(end = spacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(shoppingHeaderDiscSize)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant.copy(alpha = 0.40f))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.CaretLeft,
                            contentDescription = "Volver a listas",
                            tint = colors.onSurface,
                            size = 18.dp,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                        BasicText(
                            text = list.name.uppercase(),
                            style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                HeaderCreatePill(
                    label = "Agregar",
                    onClick = { showAddItemSheet = true },
                )
            }

            // Borderless Hero Total
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                BasicText(
                    text = if (missingPrices > 0) {
                        "SUBTOTAL CONOCIDO · ${list.currencyCode}"
                    } else {
                        "TOTAL ESTIMADO · ${list.currencyCode}"
                    },
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
                BasicText(
                    text = if (privacyHidden) "${totalFmt.symbol} •••" else "${totalFmt.symbol} ${totalFmt.amount}",
                    style = typography.display.copy(fontSize = 34.sp, color = colors.onSurface),
                )
                if (missingPrices > 0) {
                    BasicText(
                        text = if (missingPrices == 1) {
                            "FALTA 1 PRECIO POR ANOTAR EN EL MERCADO"
                        } else {
                            "FALTAN $missingPrices PRECIOS POR ANOTAR EN EL MERCADO"
                        },
                        style = typography.monoLabel.copy(color = colors.primary),
                    )
                }
                BasicText(
                    text = "${list.checkedCount()} DE ${list.items.size} PRODUCTOS MARCADOS",
                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurface3),
                )
            }

            // Flat items list directly on dot-matrix canvas (ZERO nested cards!)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText("PRODUCTOS", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                    BasicText(
                        text = "${list.items.size.toString().padStart(2, '0')} ÍTEMS",
                        style = typography.monoLabel.copy(color = colors.onSurface3),
                    )
                }
                NothingDottedHorizontalDivider()

                if (list.items.isEmpty()) {
                    BasicText(
                        text = "Sin productos todavía. Usa Agregar arriba a la derecha.",
                        style = typography.body.copy(color = colors.onSurfaceVariant),
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        list.items.forEach { item ->
                            val lineMoney = Money(item.lineTotal(), CurrencyCode(list.currencyCode))
                            val lineFmt = MoneyDisplayFormatter.format(lineMoney)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleItem(item.id) }
                                    .padding(vertical = spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (item.checked) colors.primary else colors.surfaceVariant, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (item.checked) {
                                        NoMoneyIcon(
                                            icon = PhosphorIcons.Regular.Check,
                                            contentDescription = "Marcado",
                                            tint = onColorFor(colors.primary),
                                            size = 13.dp,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    BasicText(
                                        text = item.name,
                                        style = typography.bodyStrong.copy(
                                            color = if (item.checked) colors.onSurface3 else colors.onSurface,
                                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    BasicText(
                                        text = if (item.hasPrice) {
                                            "${item.quantity} × ${item.unitPrice} ${list.currencyCode}"
                                        } else {
                                            "${item.quantity} × PRECIO PENDIENTE"
                                        },
                                        style = typography.monoLabel.copy(
                                            fontSize = 9.5.sp,
                                            color = if (item.hasPrice) colors.onSurfaceVariant else colors.primary,
                                        ),
                                    )
                                }
                                if (item.hasPrice) {
                                    BasicText(
                                        text = if (privacyHidden) "${lineFmt.symbol} •••" else "${lineFmt.symbol} ${lineFmt.amount}",
                                        style = typography.display.copy(fontSize = 14.sp, color = colors.onSurface),
                                        modifier = Modifier
                                            .semantics { contentDescription = "Precio de ${item.name}" }
                                            .clickable { editingPriceItemId = item.id }
                                            .padding(vertical = spacing.xs),
                                    )
                                } else {
                                    Chip(
                                        label = "Precio",
                                        onClick = { editingPriceItemId = item.id },
                                        modifier = Modifier.semantics { contentDescription = "Precio de ${item.name}" },
                                    )
                                }
                                NoMoneyIcon(
                                    icon = PhosphorIcons.Regular.Trash,
                                    contentDescription = "Quitar producto",
                                    tint = colors.onSurface3,
                                    size = 16.dp,
                                    modifier = Modifier.clickable { onRemoveItem(item.id) },
                                )
                            }
                            NothingDottedHorizontalDivider()
                        }
                    }
                }
            }

            if (list.items.isNotEmpty() || list.isCompleted) {
                PrimaryCtaButton(
                    label = if (list.isCompleted) "Reactivar lista" else "Completar compra",
                    onClick = onToggleComplete,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            TextButton(
                label = "Eliminar lista",
                tint = semantic.destructive.fg,
                leadingIcon = PhosphorIcons.Regular.Trash,
                onClick = { confirmingDelete = true },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(dockClearance + spacing.xl))
        }

        NoMoneyAlertDialog(
            visible = confirmingDelete,
            icon = PhosphorIcons.Regular.Trash,
            title = "Eliminar lista",
            message = "Esta lista de compras y sus productos se eliminarán permanentemente.",
            confirmLabel = "Eliminar",
            cancelLabel = "Cancelar",
            tone = AlertTone.Destructive,
            onConfirm = {
                confirmingDelete = false
                onDelete()
            },
            onDismiss = { confirmingDelete = false },
        )

        // Clean Add Product bottom sheet (zero nested cards on the main screen!)
        var itemName by rememberSaveable(showAddItemSheet) { mutableStateOf("") }
        var itemQty by rememberSaveable(showAddItemSheet) { mutableStateOf("1") }
        var itemPrice by rememberSaveable(showAddItemSheet) { mutableStateOf("") }
        NoMoneyBottomSheet(visible = showAddItemSheet, onDismiss = { showAddItemSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl, vertical = spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                    BasicText(
                        text = "AGREGAR PRODUCTO",
                        style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
                    )
                }
                NoMoneyTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = "PRODUCTO",
                    placeholder = "Ej. Café, Arroz",
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    NoMoneyTextField(
                        value = itemQty,
                        onValueChange = { itemQty = it },
                        label = "CANT.",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    NoMoneyTextField(
                        value = itemPrice,
                        onValueChange = { itemPrice = it },
                        label = "PRECIO OPCIONAL (${list.currencyCode})",
                        placeholder = "En el mercado",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1.6f),
                    )
                }
                PrimaryCtaButton(
                    label = "Guardar producto",
                    enabled = itemName.isNotBlank(),
                    onClick = {
                        onAddItem(itemName, itemQty, itemPrice)
                        showAddItemSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(spacing.md))
            }
        }

        var draftMarketPrice by rememberSaveable(editingPriceItem?.id) {
            mutableStateOf(editingPriceItem?.unitPrice.orEmpty())
        }
        NoMoneyBottomSheet(
            visible = editingPriceItem != null,
            onDismiss = { editingPriceItemId = null },
        ) {
            val targetItem = editingPriceItem
            if (targetItem != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xl, vertical = spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                        BasicText(
                            text = targetItem.name.uppercase(),
                            style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    NoMoneyTextField(
                        value = draftMarketPrice,
                        onValueChange = { draftMarketPrice = it },
                        label = "PRECIO UNITARIO (${list.currencyCode})",
                        placeholder = "Sin precio todavía",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Campo precio en mercado" },
                    )
                    PrimaryCtaButton(
                        label = "Guardar precio",
                        onClick = {
                            onUpdateItemPrice(targetItem.id, draftMarketPrice)
                            editingPriceItemId = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (targetItem.hasPrice) {
                        TextButton(
                            label = "Dejar sin precio",
                            onClick = {
                                onUpdateItemPrice(targetItem.id, "")
                                editingPriceItemId = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(spacing.md))
                }
            }
        }
    }
}

private fun shortMonthEs(month: Int): String = when (month) {
    1 -> "ENE"
    2 -> "FEB"
    3 -> "MAR"
    4 -> "ABR"
    5 -> "MAY"
    6 -> "JUN"
    7 -> "JUL"
    8 -> "AGO"
    9 -> "SEP"
    10 -> "OCT"
    11 -> "NOV"
    12 -> "DIC"
    else -> ""
}
