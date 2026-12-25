package com.nomoney.feature.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowsLeftRight
import com.adamglin.phosphoricons.regular.CaretLeft
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.PencilSimple
import com.adamglin.phosphoricons.regular.Sliders
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.EntryType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.money.MoneySign
import com.nomoney.ui.button.PrimaryCtaButton
import com.nomoney.ui.button.TextButton
import com.nomoney.ui.chip.Chip
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.entry.EntryRow
import com.nomoney.ui.feedback.LocalPrivacyHidden
import com.nomoney.ui.field.NoMoneyTextField
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock

private val displayRateMode = DecimalMode(
    decimalPrecision = 16,
    roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
    scale = 2L,
)

private val conversionRateMode = DecimalMode(
    decimalPrecision = 16,
    roundingMode = RoundingMode.ROUND_HALF_TO_EVEN,
    scale = 6L,
)

private val displayCurrencyChoices = listOf("USD", "VES", "USDT", "EUR")

/** Standard Nothing OS sub-screen circular back/edit disc (`40dp`, matching Budgets/Goals/Reports). */
private val detailHeaderDiscSize: Dp = 40.dp

private enum class AccountMovementFilter(val label: String) {
    ALL("TODOS"),
    INCOME("INGRESOS"),
    EXPENSE("GASTOS"),
    TRANSFER("TRANSFERENCIAS"),
}

internal fun convertVerifiedDisplayAmountOrNull(
    amount: BigDecimal,
    from: String,
    to: String,
    verifiedBcvUsdRate: BigDecimal?,
    verifiedBcvEurRate: BigDecimal?,
    verifiedUsdtRate: BigDecimal?,
): Money? {
    if (from == to) return Money(amount, CurrencyCode(to))
    val fromVes = verifiedVesRateFor(from, verifiedBcvUsdRate, verifiedBcvEurRate, verifiedUsdtRate) ?: return null
    val toVes = verifiedVesRateFor(to, verifiedBcvUsdRate, verifiedBcvEurRate, verifiedUsdtRate) ?: return null
    if (toVes <= BigDecimal.ZERO) return null
    val converted = (amount * fromVes).divide(toVes, displayRateMode)
    return Money(converted, CurrencyCode(to))
}

internal fun suggestedConversionRateOrNull(
    from: String,
    to: String,
    verifiedBcvUsdRate: BigDecimal?,
    verifiedBcvEurRate: BigDecimal?,
    verifiedUsdtRate: BigDecimal?,
): BigDecimal? {
    if (from == to) return BigDecimal.ONE
    val fromVes = verifiedVesRateFor(from, verifiedBcvUsdRate, verifiedBcvEurRate, verifiedUsdtRate) ?: return null
    val toVes = verifiedVesRateFor(to, verifiedBcvUsdRate, verifiedBcvEurRate, verifiedUsdtRate) ?: return null
    if (toVes <= BigDecimal.ZERO) return null
    return fromVes.divide(toVes, conversionRateMode)
}

private fun verifiedVesRateFor(
    currency: String,
    verifiedBcvUsdRate: BigDecimal?,
    verifiedBcvEurRate: BigDecimal?,
    verifiedUsdtRate: BigDecimal?,
): BigDecimal? = when (currency) {
    "VES" -> BigDecimal.ONE
    "USD" -> verifiedBcvUsdRate?.takeIf { it > BigDecimal.ZERO }
    "EUR" -> verifiedBcvEurRate?.takeIf { it > BigDecimal.ZERO }
    "USDT" -> verifiedUsdtRate?.takeIf { it > BigDecimal.ZERO }
    else -> null
}

/**
 * Flat Nothing OS Account Detail screen aligned 1:1 with `design/detalle-de-cuenta/01-resumen-directo.html`
 * and `TransactionsListScreen`:
 * - Zero nested cards: hero, monthly summary, search/tabs, and history all breathe directly on the
 *   dot-matrix canvas separated by `NothingDottedHorizontalDivider`.
 * - Zero excessive buttons: header carries only Back + Edit; currency conversion sits as a discreet
 *   text action only when positive balance exists.
 */
@Composable
internal fun AccountDetailScreen(
    item: AccountBalanceItem,
    isWallet: Boolean,
    verifiedBcvUsdRate: BigDecimal? = null,
    verifiedBcvEurRate: BigDecimal? = null,
    verifiedUsdtRate: BigDecimal? = null,
    onSelectDisplayCurrency: (String?) -> Unit = {},
    onConvertAccount: (
        newAccountName: String,
        targetCurrencyCode: String,
        confirmedRateRaw: String,
        destinationAmountRaw: String,
        onDone: () -> Unit,
    ) -> Unit = { _, _, _, _, _ -> },
    onTransfer: () -> Unit = {},
    onReconcile: () -> Unit = {},
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semantic = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val privacyHidden = LocalPrivacyHidden.current
    val tz = remember { TimeZone.currentSystemDefault() }
    val today = remember { Clock.System.todayIn(tz) }

    val nativeCode = item.account.currency.value
    val activeDisplayCode = item.account.displayCurrency?.value ?: nativeCode

    var searchQuery by rememberSaveable(item.account.id) { mutableStateOf("") }
    var activeFilter by rememberSaveable(item.account.id) { mutableStateOf(AccountMovementFilter.ALL) }
    var monthOffset by rememberSaveable(item.account.id) { mutableIntStateOf(0) }
    var showConvertSheet by rememberSaveable(item.account.id) { mutableStateOf(false) }

    val selectedMonthStart = remember(today, monthOffset) {
        val base = LocalDate(today.year, today.month, 1)
        when {
            monthOffset > 0 -> base.plus(DatePeriod(months = monthOffset))
            monthOffset < 0 -> base.minus(DatePeriod(months = -monthOffset))
            else -> base
        }
    }

    val monthMovements = remember(item.movements, selectedMonthStart, tz) {
        item.movements.filter { entry ->
            val d = entry.occurredAt.toLocalDateTime(tz).date
            d.year == selectedMonthStart.year && d.month == selectedMonthStart.month
        }
    }

    val (monthIncome, monthExpense) = remember(monthMovements, item.account.id, item.account.currency) {
        var inc = BigDecimal.ZERO
        var exp = BigDecimal.ZERO
        for (entry in monthMovements) {
            val posting = entry.postings.firstOrNull { it.accountId == item.account.id && it.currency == item.account.currency }
                ?: continue
            when (entry.entryType) {
                EntryType.INCOME -> if (posting.amount > BigDecimal.ZERO) inc += posting.amount
                EntryType.EXPENSE -> if (posting.amount < BigDecimal.ZERO) exp += posting.amount.abs()
                else -> Unit
            }
        }
        Money(inc, item.account.currency) to Money(exp, item.account.currency)
    }

    val filteredMovements = remember(monthMovements, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        monthMovements.filter { entry ->
            val matchesType = when (activeFilter) {
                AccountMovementFilter.ALL -> true
                AccountMovementFilter.INCOME -> entry.entryType == EntryType.INCOME
                AccountMovementFilter.EXPENSE -> entry.entryType == EntryType.EXPENSE
                AccountMovementFilter.TRANSFER -> entry.entryType == EntryType.TRANSFER
            }
            val matchesQuery = q.isEmpty() ||
                entry.payee?.lowercase()?.contains(q) == true ||
                entry.note?.lowercase()?.contains(q) == true
            matchesType && matchesQuery
        }
    }

    val groupedByDay = remember(filteredMovements, tz) {
        filteredMovements.groupBy { it.occurredAt.toLocalDateTime(tz).date }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.xxl),
        ) {
            // Header: [CaretLeft] + 6dp Signal Red dot + Ndot57 "CUENTA" + [PencilSimple]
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
                            .size(detailHeaderDiscSize)
                            .clip(CircleShape)
                            .background(colors.surfaceVariant.copy(alpha = 0.40f))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        NoMoneyIcon(
                            icon = PhosphorIcons.Regular.CaretLeft,
                            contentDescription = "Volver a cuentas",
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
                            text = "CUENTA",
                            style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(detailHeaderDiscSize)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant.copy(alpha = 0.40f))
                        .clickable(onClick = onEdit),
                    contentAlignment = Alignment.Center,
                ) {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.PencilSimple,
                        contentDescription = "Editar cuenta",
                        tint = colors.onSurface,
                        size = 18.dp,
                    )
                }
            }

            // Flat Hero directly on dot-matrix canvas
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val kind = if (isWallet) "WALLET / CRYPTO" else when (item.account.accountType) {
                        AccountType.CASH -> "EFECTIVO"
                        AccountType.BANK -> "BANCO"
                        AccountType.CARD, AccountType.CREDIT_CARD_RESERVED -> "TARJETA"
                        AccountType.SAVINGS -> "AHORRO"
                    }
                    BasicText(
                        text = "$kind · $nativeCode",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    if (item.balance.amount > BigDecimal.ZERO) {
                        BasicText(
                            text = "CONVERTIR MONEDA →",
                            style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showConvertSheet = true },
                            ),
                        )
                    }
                }
                BasicText(
                    text = item.account.name,
                    style = typography.headline.copy(color = colors.onSurface),
                )
                Spacer(Modifier.height(spacing.md))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "SALDO DISPONIBLE",
                        style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
                    )
                    val currencyTabs = remember(nativeCode) {
                        (listOf(nativeCode) + displayCurrencyChoices).distinct()
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        currencyTabs.forEach { code ->
                            val active = activeDisplayCode == code
                            Column(
                                modifier = Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        onSelectDisplayCurrency(if (code == nativeCode) null else code)
                                    },
                                ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                BasicText(
                                    text = code,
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
                }

                BasicText(
                    text = formatDetailMoney(item.balance, privacyHidden),
                    style = typography.display.copy(fontSize = 34.sp, color = colors.onSurface),
                )

                if (activeDisplayCode != nativeCode) {
                    val equivalent = convertVerifiedDisplayAmountOrNull(
                        amount = item.balance.amount,
                        from = nativeCode,
                        to = activeDisplayCode,
                        verifiedBcvUsdRate = verifiedBcvUsdRate,
                        verifiedBcvEurRate = verifiedBcvEurRate,
                        verifiedUsdtRate = verifiedUsdtRate,
                    )
                    BasicText(
                        text = equivalent?.let { "≈ ${formatDetailMoney(it, privacyHidden)}" }
                            ?: "EQUIVALENTE EN $activeDisplayCode · NO DISPONIBLE",
                        style = typography.monoLabel.copy(
                            color = if (equivalent != null) colors.onSurfaceVariant else colors.primary,
                        ),
                    )
                }
            }

            // Compact account actions row with project-standard Chip controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Chip(
                    label = "Transferir",
                    onClick = onTransfer,
                )
                Chip(
                    label = "Ajustar saldo",
                    onClick = onReconcile,
                )
            }

            // Flat Month Summary directly on dot-matrix canvas between dotted hairlines (matches 01-resumen-directo.html)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.CaretLeft,
                        contentDescription = "Mes anterior",
                        tint = colors.onSurfaceVariant,
                        size = 16.dp,
                        modifier = Modifier.clickable { monthOffset -= 1 }.padding(spacing.xs),
                    )
                    BasicText(
                        text = "${spanishMonthName(selectedMonthStart.monthNumber).uppercase()} ${selectedMonthStart.year}",
                        style = typography.monoLabel.copy(color = colors.onSurface),
                    )
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.CaretRight,
                        contentDescription = "Mes siguiente",
                        tint = colors.onSurfaceVariant,
                        size = 16.dp,
                        modifier = Modifier.clickable { monthOffset += 1 }.padding(spacing.xs),
                    )
                }
                NothingDottedHorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        BasicText(
                            text = "INGRESOS · MES",
                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        )
                        BasicText(
                            text = "↑ +${formatDetailMoney(monthIncome, privacyHidden)}",
                            style = typography.bodyStrong.copy(color = semantic.income.fg),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    NothingDottedVerticalDivider(modifier = Modifier.fillMaxHeight().padding(horizontal = spacing.md))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        BasicText(
                            text = "EGRESOS · MES",
                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        )
                        BasicText(
                            text = "↓ −${formatDetailMoney(monthExpense, privacyHidden)}",
                            style = typography.bodyStrong.copy(
                                color = if (monthExpense.amount > BigDecimal.ZERO) colors.primary else colors.onSurface,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                NothingDottedHorizontalDivider()
            }

            // Search + Borderless Type Tabs (matches TransactionsListScreen 1:1)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xl)) {
                NoMoneyTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "BUSCAR",
                    placeholder = "Concepto o nota...",
                    modifier = Modifier.fillMaxWidth(),
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    AccountMovementFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        Column(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { activeFilter = filter },
                                )
                                .padding(vertical = spacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            BasicText(
                                text = filter.label,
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
            }

            // Flat History directly on dot-matrix canvas (ZERO card wrapper around EntryRow!)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText("MOVIMIENTOS", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                    BasicText(
                        text = "${filteredMovements.size.toString().padStart(2, '0')} REGISTROS",
                        style = typography.monoLabel.copy(color = colors.onSurface3),
                    )
                }
                NothingDottedHorizontalDivider()

                if (groupedByDay.isEmpty()) {
                    BasicText(
                        text = if (searchQuery.isNotBlank() || activeFilter != AccountMovementFilter.ALL) {
                            "Sin movimientos que coincidan con el filtro."
                        } else {
                            "Sin movimientos en ${spanishMonthName(selectedMonthStart.monthNumber).lowercase()}."
                        },
                        style = typography.body.copy(color = colors.onSurfaceVariant),
                    )
                } else {
                    groupedByDay.entries.forEachIndexed { index, (day, entries) ->
                        var dayIn = BigDecimal.ZERO
                        var dayOut = BigDecimal.ZERO
                        entries.forEach { entry ->
                            val p = entry.postings.firstOrNull { it.accountId == item.account.id }
                            if (p != null) {
                                if (p.amount > BigDecimal.ZERO) dayIn += p.amount
                                else if (p.amount < BigDecimal.ZERO) dayOut += p.amount.abs()
                            }
                        }
                        Column(
                            modifier = Modifier.padding(top = if (index > 0) spacing.xxl else 0.dp),
                            verticalArrangement = Arrangement.spacedBy(spacing.sm),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = "${day.day.toString().padStart(2, '0')} ${spanishMonthShort(day.monthNumber).uppercase()}",
                                    modifier = Modifier.weight(1f),
                                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                                    if (dayIn > BigDecimal.ZERO) {
                                        BasicText(
                                            text = "+${formatDetailMoney(Money(dayIn, item.account.currency), privacyHidden)}",
                                            style = typography.monoLabel.copy(color = semantic.income.fg),
                                        )
                                    }
                                    if (dayOut > BigDecimal.ZERO) {
                                        BasicText(
                                            text = "−${formatDetailMoney(Money(dayOut, item.account.currency), privacyHidden)}",
                                            style = typography.monoLabel.copy(color = colors.primary),
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                NothingDottedHorizontalDivider()
                                entries.forEachIndexed { rowIdx, entry ->
                                    if (rowIdx > 0) NothingDottedHorizontalDivider()
                                val posting = entry.postings.firstOrNull { it.accountId == item.account.id }
                                val role = when (entry.entryType) {
                                    EntryType.INCOME -> semantic.income
                                    EntryType.EXPENSE -> semantic.expense
                                    EntryType.TRANSFER -> semantic.transfer
                                    EntryType.ADJUSTMENT -> semantic.adjustment
                                }
                                val icon = when (entry.entryType) {
                                    EntryType.INCOME -> NoMoneySemanticIcons.income
                                    EntryType.EXPENSE -> NoMoneySemanticIcons.expense
                                    EntryType.TRANSFER -> NoMoneySemanticIcons.transfer
                                    EntryType.ADJUSTMENT -> NoMoneySemanticIcons.adjustment
                                }
                                val label = when (entry.entryType) {
                                    EntryType.INCOME -> "Ingreso"
                                    EntryType.EXPENSE -> "Gasto"
                                    EntryType.TRANSFER -> "Transferencia"
                                    EntryType.ADJUSTMENT -> "Ajuste"
                                }
                                val localTime = entry.occurredAt.toLocalDateTime(tz)
                                val hh = localTime.hour.toString().padStart(2, '0')
                                val mm = localTime.minute.toString().padStart(2, '0')
                                val amountStr = posting?.let {
                                    val money = Money(it.amount, it.currency)
                                    val formatted = MoneyDisplayFormatter.format(money)
                                    val sign = if (formatted.sign == MoneySign.NEGATIVE) "−" else "+"
                                    if (privacyHidden) "$sign${formatted.symbol} •••" else "$sign${formatted.symbol} ${formatted.amount}"
                                } ?: "No disponible"
                                val subtitle = buildString {
                                    append("$hh:$mm · $label")
                                    entry.note?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                }
                                    EntryRow(
                                        icon = { NoMoneyIcon(icon, contentDescription = null, tint = role.fg) },
                                        iconContainerColor = role.bg,
                                        title = entry.payee?.takeIf { it.isNotBlank() } ?: label,
                                        subtitle = subtitle,
                                        amount = amountStr,
                                        amountColor = role.fg,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                NothingDottedHorizontalDivider()
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(dockClearance + spacing.xl))
        }

        AccountCurrencyConversionSheet(
            visible = showConvertSheet,
            item = item,
            verifiedBcvUsdRate = verifiedBcvUsdRate,
            verifiedBcvEurRate = verifiedBcvEurRate,
            verifiedUsdtRate = verifiedUsdtRate,
            onDismiss = { showConvertSheet = false },
            onConfirm = { newName, targetCode, rateRaw, destAmountRaw ->
                onConvertAccount(newName, targetCode, rateRaw, destAmountRaw) {
                    showConvertSheet = false
                }
            },
        )
    }
}

@Composable
private fun AccountCurrencyConversionSheet(
    visible: Boolean,
    item: AccountBalanceItem,
    verifiedBcvUsdRate: BigDecimal?,
    verifiedBcvEurRate: BigDecimal?,
    verifiedUsdtRate: BigDecimal?,
    onDismiss: () -> Unit,
    onConfirm: (newAccountName: String, targetCurrency: String, rateRaw: String, destinationAmountRaw: String) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val nativeCode = item.account.currency.value
    val targets = remember(nativeCode) { displayCurrencyChoices.filterNot { it == nativeCode } }
    var targetCurrency by rememberSaveable(item.account.id, visible) { mutableStateOf(targets.first()) }
    var newAccountName by rememberSaveable(item.account.id, visible) { mutableStateOf("${item.account.name} (${targets.first()})") }
    var rateText by rememberSaveable(item.account.id, visible) {
        val suggested = suggestedConversionRateOrNull(nativeCode, targets.first(), verifiedBcvUsdRate, verifiedBcvEurRate, verifiedUsdtRate)
        mutableStateOf(suggested?.toStringExpanded() ?: "")
    }

    val hasPositiveBalance = item.balance.amount > BigDecimal.ZERO
    val parsedRate = runCatching { BigDecimal.parseString(rateText.trim().replace(',', '.')) }.getOrNull()
        ?.takeIf { it > BigDecimal.ZERO }
    val computedDestination = parsedRate?.let { rate ->
        item.balance.amount.multiply(rate).roundSignificand(displayRateMode)
    }

    NoMoneyBottomSheet(visible = visible, onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
                BasicText(
                    text = "CONVERTIR CUENTA",
                    style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
                )
            }
            BasicText(
                text = "Crea una cuenta nueva en la moneda destino y transfiere todo el saldo con tasa confirmada. La cuenta actual conserva su historial y queda en cero.",
                style = typography.body.copy(color = colors.onSurfaceVariant),
            )
            if (!hasPositiveBalance) {
                BasicText(
                    text = "SALDO POSITIVO REQUERIDO",
                    style = typography.monoLabel.copy(color = colors.primary),
                )
                TextButton(label = "Cerrar", onClick = onDismiss)
            } else {
                BasicText(
                    text = "SALDO A TRANSFERIR · ${formatDetailMoney(item.balance)}",
                    style = typography.monoLabel.copy(color = colors.onSurface),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                ) {
                    targets.forEach { code ->
                        val selected = targetCurrency == code
                        Column(
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        targetCurrency = code
                                        newAccountName = "${item.account.name} ($code)"
                                        val suggested = suggestedConversionRateOrNull(nativeCode, code, verifiedBcvUsdRate, verifiedBcvEurRate, verifiedUsdtRate)
                                        rateText = suggested?.toStringExpanded() ?: ""
                                    },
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
                NoMoneyTextField(
                    value = newAccountName,
                    onValueChange = { newAccountName = it },
                    label = "NUEVA CUENTA",
                    modifier = Modifier.fillMaxWidth(),
                )
                NoMoneyTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = "TASA CONFIRMADA (1 $nativeCode → $targetCurrency)",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.fillMaxWidth(),
                )
                BasicText(
                    text = computedDestination?.let {
                        "RECIBIRÁS · ${formatDetailMoney(Money(it, CurrencyCode(targetCurrency)))}"
                    } ?: "INGRESA UNA TASA VÁLIDA PARA CALCULAR",
                    style = typography.monoLabel.copy(
                        color = if (computedDestination != null) colors.onSurface else colors.onSurfaceVariant,
                    ),
                )
                PrimaryCtaButton(
                    label = "Confirmar conversión",
                    enabled = newAccountName.isNotBlank() && computedDestination != null && computedDestination > BigDecimal.ZERO,
                    onClick = {
                        val dest = computedDestination ?: return@PrimaryCtaButton
                        onConfirm(newAccountName.trim(), targetCurrency, rateText.trim(), dest.toStringExpanded())
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(spacing.md))
        }
    }
}

private fun formatDetailMoney(money: Money, privacyHidden: Boolean = false): String {
    val formatted = MoneyDisplayFormatter.format(money)
    if (privacyHidden) return "${formatted.symbol} •••"
    val sign = if (formatted.sign == MoneySign.NEGATIVE) "−" else ""
    return "$sign${formatted.symbol} ${formatted.amount}"
}

private fun spanishMonthName(month: Int): String = when (month) {
    1 -> "Enero"
    2 -> "Febrero"
    3 -> "Marzo"
    4 -> "Abril"
    5 -> "Mayo"
    6 -> "Junio"
    7 -> "Julio"
    8 -> "Agosto"
    9 -> "Septiembre"
    10 -> "Octubre"
    11 -> "Noviembre"
    12 -> "Diciembre"
    else -> ""
}

private fun spanishMonthShort(month: Int): String = when (month) {
    1 -> "ene"
    2 -> "feb"
    3 -> "mar"
    4 -> "abr"
    5 -> "may"
    6 -> "jun"
    7 -> "jul"
    8 -> "ago"
    9 -> "sep"
    10 -> "oct"
    11 -> "nov"
    12 -> "dic"
    else -> ""
}
