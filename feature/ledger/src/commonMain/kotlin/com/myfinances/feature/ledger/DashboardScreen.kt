package com.myfinances.feature.ledger

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Eye
import com.adamglin.phosphoricons.regular.EyeSlash
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.Wallet
import com.adamglin.phosphoricons.regular.X
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.dimension.dockClearance
import com.myfinances.designsystem.dimension.emptyStateIconSize
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ledger.domain.AlertLevel
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.money.MoneyDisplayFormatter
import com.myfinances.money.MoneySign
import com.myfinances.reporting.domain.AccountBalance
import com.myfinances.reporting.domain.DashboardHome
import com.myfinances.reporting.domain.RecentEntry
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.modal.BiyuyoBottomSheet

internal const val dashboardEntryRowTestTag = "DashboardRecentEntryRow"

@Immutable
data class DashboardProfileOption(
    val id: String,
    val name: String,
    val defaultCurrency: String = "USD",
    val isDefault: Boolean = false,
)

/**
 * Compact live-rate snapshot supplied by the composition root so `:feature:ledger`
 * stays decoupled from `:shared:exchange`.
 */
@Immutable
data class DashboardRatesStrip(
    val bcvUsd: String? = null,
    val bcvEur: String? = null,
    val usdt: String? = null,
    val bcvUsdRate: BigDecimal? = null,
    val bcvEurRate: BigDecimal? = null,
    val usdtRate: BigDecimal? = null,
)

private val headerIconCircleSize: Dp = 38.dp
private val flowBadgeSize: Dp = 28.dp
private val entryBadgeSize: Dp = 38.dp
private val balanceCardMinWidth: Dp = 196.dp
private val balanceCardPadding: Dp = 20.dp
private val trendChartHeight: Dp = 44.dp

private val heroAmountFontSize = 42.sp
private val balanceCardAmountFontSize = 22.sp
private val flowAmountFontSize = 20.sp
private val rowAmountFontSize = 15.sp
private val rateStripValueFontSize = 13.sp

private val consolidationDecimalMode = DecimalMode(
    decimalPrecision = 12,
    roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
)

/**
 * Clean Nothing OS Home screen:
 * - Hero consolidated balance breathing directly on the dot-matrix canvas (no box-in-box)
 *   with interactive display currency switcher (`USD` / `EUR` / `USDT`), monthly net delta,
 *   and minimalist dot-matrix trend chart.
 * - Horizontally scrollable native-currency balance cards ("Mis balances") with zero truncation.
 * - Clean monthly income & expense cards (no decorative dot clutter).
 * - Live rates strip -> Converter, and rich recent-movements cards (category/note + account + time).
 */
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onAddEntry: () -> Unit = {},
    onEntryClick: (String) -> Unit = {},
    onSeeAllTransactions: () -> Unit = {},
    onOpenConverter: () -> Unit = {},
    ratesStrip: DashboardRatesStrip? = null,
    profiles: List<DashboardProfileOption> = emptyList(),
    activeProfileId: String? = null,
    onSelectProfile: (String?) -> Unit = {},
    onCreateProfile: (name: String, defaultCurrency: String) -> Unit = { _, _ -> },
    onArchiveProfile: (String) -> Unit = {},
) {
    var profileSheetOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        when (state) {
            DashboardUiState.Loading -> Box(modifier = Modifier.fillMaxSize())
            DashboardUiState.Empty -> DashboardEmptyState(
                onAddEntry = onAddEntry,
                onOpenConverter = onOpenConverter,
                ratesStrip = ratesStrip,
                profiles = profiles,
                activeProfileId = activeProfileId,
                onOpenProfileSwitcher = { profileSheetOpen = true },
                modifier = Modifier.fillMaxSize(),
            )
            is DashboardUiState.Populated -> DashboardPopulatedState(
                home = state.home,
                onEntryClick = onEntryClick,
                onSeeAllTransactions = onSeeAllTransactions,
                onOpenConverter = onOpenConverter,
                ratesStrip = ratesStrip,
                profiles = profiles,
                activeProfileId = activeProfileId,
                onOpenProfileSwitcher = { profileSheetOpen = true },
                modifier = Modifier.fillMaxSize(),
            )
            DashboardUiState.Failed -> DashboardFailedState(onRetry = onRetry, modifier = Modifier.fillMaxSize())
        }

        BiyuyoBottomSheet(
            visible = profileSheetOpen,
            onDismiss = { profileSheetOpen = false },
        ) {
            ProfileSwitcherSheetContent(
                profiles = profiles,
                activeProfileId = activeProfileId,
                onSelect = { chosen ->
                    onSelectProfile(chosen)
                    profileSheetOpen = false
                },
                onCreate = { name, currency ->
                    onCreateProfile(name, currency)
                    profileSheetOpen = false
                },
                onArchive = onArchiveProfile,
            )
        }
    }
}

@Composable
private fun DashboardHeader(
    privacyHidden: Boolean,
    onTogglePrivacy: () -> Unit,
    profiles: List<DashboardProfileOption>,
    activeProfileId: String?,
    onOpenProfileSwitcher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    val spacing = BiyuyoTheme.spacing
    val style = LocalSurfaceStyle.current

    val activeProfile = profiles.firstOrNull { it.id == activeProfileId }
    val profileTitle = when {
        profiles.isEmpty() -> DashboardLabels.BRAND_TITLE
        activeProfileId == null -> "Todos"
        activeProfile != null -> activeProfile.name
        else -> DashboardLabels.BRAND_TITLE
    }
    val initials = when {
        profiles.isEmpty() -> "BY"
        activeProfileId == null -> "ALL"
        else -> profileTitle.trim().take(2).uppercase().ifEmpty { "PE" }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (profiles.isEmpty()) {
            BasicText(
                text = DashboardLabels.BRAND_TITLE,
                style = typography.headline.copy(color = colors.onSurface),
            )
        } else {
            Row(
                modifier = Modifier
                    .clip(BiyuyoTheme.shapes.pill)
                    .clickable(onClick = onOpenProfileSwitcher)
                    .padding(end = spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(headerIconCircleSize)
                        .background(colors.surface3, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = initials,
                        style = typography.monoLabel.copy(color = colors.onSurface),
                    )
                }
                BasicText(
                    text = profileTitle,
                    style = typography.headline.copy(color = colors.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BiyuyoIcon(
                    icon = PhosphorIcons.Regular.CaretDown,
                    contentDescription = "Cambiar perfil",
                    tint = colors.onSurfaceVariant,
                    size = 16.dp,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(headerIconCircleSize)
                .clip(CircleShape)
                .then(style.surfaceModifier(CircleShape, SurfaceRole.Button, tint = colors.surfaceVariant))
                .clickable(onClick = onTogglePrivacy),
            contentAlignment = Alignment.Center,
        ) {
            BiyuyoIcon(
                icon = if (privacyHidden) PhosphorIcons.Regular.EyeSlash else PhosphorIcons.Regular.Eye,
                contentDescription = DashboardLabels.TOGGLE_PRIVACY,
                tint = colors.onSurface,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun ProfileSwitcherSheetContent(
    profiles: List<DashboardProfileOption>,
    activeProfileId: String?,
    onSelect: (String?) -> Unit,
    onCreate: (name: String, defaultCurrency: String) -> Unit,
    onArchive: (String) -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    var creating by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var newCurrency by rememberSaveable { mutableStateOf("USD") }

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
                text = if (creating) "Nuevo perfil" else "Perfiles",
                style = typography.title.copy(color = colors.onSurface),
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (creating) colors.surface3 else colors.primary, CircleShape)
                    .clickable { creating = !creating },
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(
                    icon = if (creating) PhosphorIcons.Regular.X else PhosphorIcons.Regular.Plus,
                    contentDescription = "Crear perfil",
                    tint = if (creating) colors.onSurface else onColorFor(colors.primary),
                    size = 16.dp,
                )
            }
        }

        if (creating) {
            BasicTextField(
                value = newName,
                onValueChange = { newName = it },
                singleLine = true,
                cursorBrush = SolidColor(colors.primary),
                textStyle = typography.bodyStrong.copy(color = colors.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceVariant, BiyuyoTheme.shapes.formCard)
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                decorationBox = { inner ->
                    if (newName.isEmpty()) {
                        BasicText(text = "Ej. Negocio, Pareja, Viaje", style = typography.body.copy(color = colors.onSurface3))
                    }
                    inner()
                },
            )

            BasicText(text = "MONEDA PRINCIPAL", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                listOf("USD", "VES", "USDT", "EUR").forEach { code ->
                    val active = newCurrency == code
                    Box(
                        modifier = Modifier
                            .clip(BiyuyoTheme.shapes.pill)
                            .background(if (active) colors.surface3 else colors.surfaceVariant, BiyuyoTheme.shapes.pill)
                            .clickable { newCurrency = code }
                            .padding(horizontal = spacing.md, vertical = spacing.sm),
                    ) {
                        BasicText(
                            text = code,
                            style = typography.monoLabel.copy(color = if (active) colors.onSurface else colors.onSurfaceVariant),
                        )
                    }
                }
            }

            val valid = newName.trim().isNotEmpty()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BiyuyoTheme.shapes.pill)
                    .background(if (valid) colors.primary else colors.surfaceVariant, BiyuyoTheme.shapes.pill)
                    .clickable(enabled = valid) {
                        onCreate(newName.trim(), newCurrency)
                        newName = ""
                        creating = false
                    }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "CREAR PERFIL",
                    style = typography.monoLabel.copy(color = if (valid) onColorFor(colors.primary) else colors.onSurface3),
                )
            }
        } else {
            // Option 0: Global consolidated view ("Todos los perfiles")
            val allActive = activeProfileId == null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BiyuyoTheme.shapes.formCard)
                    .background(if (allActive) colors.surface3 else colors.surfaceVariant, BiyuyoTheme.shapes.formCard)
                    .clickable { onSelect(null) }
                    .padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).background(colors.surface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(text = "ALL", style = typography.monoLabel.copy(color = colors.onSurface))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(text = "Todos los perfiles", style = typography.bodyStrong.copy(color = colors.onSurface))
                        BasicText(text = "CONSOLIDADO GLOBAL", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
                    }
                }
                if (allActive) {
                    Box(modifier = Modifier.size(8.dp).background(colors.primary, CircleShape))
                }
            }

            // Individual profiles
            profiles.forEach { profile ->
                val active = activeProfileId == profile.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(BiyuyoTheme.shapes.formCard)
                        .background(if (active) colors.surface3 else colors.surfaceVariant, BiyuyoTheme.shapes.formCard)
                        .clickable { onSelect(profile.id) }
                        .padding(horizontal = spacing.lg, vertical = spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).background(colors.surface, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = profile.name.trim().take(2).uppercase(),
                                style = typography.monoLabel.copy(color = colors.onSurface),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                text = profile.name,
                                style = typography.bodyStrong.copy(color = colors.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                text = "MONEDA · ${profile.defaultCurrency}",
                                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!profile.isDefault) {
                            BiyuyoIcon(
                                icon = PhosphorIcons.Regular.Trash,
                                contentDescription = "Archivar perfil",
                                tint = colors.onSurfaceVariant,
                                size = 16.dp,
                                modifier = Modifier.clickable { onArchive(profile.id) },
                            )
                        }
                        if (active) {
                            Box(modifier = Modifier.size(8.dp).background(colors.primary, CircleShape))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun DashboardEmptyState(
    onAddEntry: () -> Unit,
    onOpenConverter: () -> Unit,
    ratesStrip: DashboardRatesStrip?,
    profiles: List<DashboardProfileOption>,
    activeProfileId: String?,
    onOpenProfileSwitcher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val style = LocalSurfaceStyle.current
    var privacyHidden by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        DashboardHeader(
            privacyHidden = privacyHidden,
            onTogglePrivacy = { privacyHidden = !privacyHidden },
            profiles = profiles,
            activeProfileId = activeProfileId,
            onOpenProfileSwitcher = onOpenProfileSwitcher,
        )

        LiveRatesStrip(ratesStrip = ratesStrip, onClick = onOpenConverter)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(style.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Card))
                .padding(spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BiyuyoIcon(
                icon = PhosphorIcons.Regular.Wallet,
                contentDescription = null,
                tint = colors.primary,
                size = emptyStateIconSize,
            )
            BasicText(
                text = DashboardLabels.EMPTY_TITLE,
                style = typography.title.copy(color = colors.onSurface, textAlign = TextAlign.Center),
            )
            BasicText(
                text = DashboardLabels.EMPTY_SUBTITLE,
                style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
            )
            FilledButton(label = DashboardLabels.EMPTY_CTA, onClick = onAddEntry)
        }

        Spacer(modifier = Modifier.height(dockClearance + spacing.xl))
    }
}

@Composable
private fun DashboardFailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = BiyuyoTheme.typography
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing

    Column(
        modifier = modifier.fillMaxSize().padding(spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = DashboardLabels.FAILED_TITLE,
            style = typography.title.copy(color = colors.onSurface, textAlign = TextAlign.Center),
        )
        BasicText(
            text = DashboardLabels.FAILED_MESSAGE,
            style = typography.body.copy(color = colors.onSurfaceVariant, textAlign = TextAlign.Center),
        )
        FilledButton(label = DashboardLabels.RETRY, onClick = onRetry)
    }
}

@Composable
private fun DashboardPopulatedState(
    home: DashboardHome,
    onEntryClick: (String) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenConverter: () -> Unit,
    ratesStrip: DashboardRatesStrip?,
    profiles: List<DashboardProfileOption>,
    activeProfileId: String?,
    onOpenProfileSwitcher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = BiyuyoTheme.spacing
    val colors = BiyuyoTheme.colors
    val semanticColors = BiyuyoTheme.semanticColors
    val typography = BiyuyoTheme.typography
    var privacyHidden by rememberSaveable { mutableStateOf(false) }
    var displayCurrencyCode by rememberSaveable { mutableStateOf("USD") }

    val displayCurrency = CurrencyCode(displayCurrencyCode)
    val consolidatedBalance = computeConsolidatedBalance(
        accountBalances = home.summary.accountBalances,
        reportingCurrency = displayCurrency,
        ratesStrip = ratesStrip,
        fallback = home.summary.totalBalance,
    )
    val heroFormatted = MoneyDisplayFormatter.format(consolidatedBalance)
    val monthTag = DashboardLabels.monthTag(home.summary.to.month.ordinal + 1, home.summary.to.year)
    val currencyBuckets = buildBalanceCards(home.summary.accountBalances, ratesStrip?.bcvUsdRate)

    val incomeFormatted = MoneyDisplayFormatter.format(home.summary.totalIncome)
    val expenseFormatted = MoneyDisplayFormatter.format(home.summary.totalExpenses)
    val netSavings = home.summary.totalIncome.amount - home.summary.totalExpenses.amount
    val netFormatted = MoneyDisplayFormatter.format(Money(netSavings, home.summary.reportingCurrency))

    val trendLevels = computeDotTrendLevels(home.recentEntries, consolidatedBalance.amount)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.xl),
    ) {
        DashboardHeader(
            privacyHidden = privacyHidden,
            onTogglePrivacy = { privacyHidden = !privacyHidden },
            profiles = profiles,
            activeProfileId = activeProfileId,
            onOpenProfileSwitcher = onOpenProfileSwitcher,
            modifier = Modifier.padding(horizontal = spacing.xl),
        )

        // Low-balance alerts banner (BalanceAlertService)
        if (home.lowBalanceAlerts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl)
                    .clip(BiyuyoTheme.shapes.card)
                    .background(colors.surfaceVariant, BiyuyoTheme.shapes.card)
                    .padding(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(8.dp).background(colors.primary, CircleShape))
                    BasicText(
                        text = "ALERTA DE SALDO MÍNIMO",
                        style = typography.monoLabel.copy(color = colors.primary),
                    )
                }
                home.lowBalanceAlerts.forEach { alert ->
                    val currentFmt = MoneyDisplayFormatter.format(alert.currentBalance)
                    val minFmt = MoneyDisplayFormatter.format(alert.minimumBalance)
                    val statusLabel = if (alert.level == AlertLevel.CRITICAL) "POR DEBAJO" else "CERCA"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                text = alert.accountName,
                                style = typography.bodyStrong.copy(color = colors.onSurface),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                text = "Mínimo: ${minFmt.symbol} ${minFmt.amount} · $statusLabel",
                                style = typography.caption.copy(color = colors.onSurfaceVariant),
                            )
                        }
                        BasicText(
                            text = if (privacyHidden) "${currentFmt.symbol} •••" else "${currentFmt.symbol} ${currentFmt.amount}",
                            style = typography.bodyStrong.copy(
                                color = if (alert.level == AlertLevel.CRITICAL) semanticColors.expense.fg else colors.onSurface,
                            ),
                        )
                    }
                }
            }
        }

        // 1. Borderless Hero Balance breathing directly on the dot-matrix canvas
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "${DashboardLabels.CONSOLIDATED_BALANCE} · $monthTag",
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    listOf("USD", "EUR", "USDT").forEach { code ->
                        val active = displayCurrencyCode == code
                        Box(
                            modifier = Modifier
                                .clip(BiyuyoTheme.shapes.pill)
                                .background(
                                    if (active) colors.surface3 else colors.surfaceVariant,
                                    BiyuyoTheme.shapes.pill,
                                )
                                .clickable { displayCurrencyCode = code }
                                .padding(horizontal = spacing.sm, vertical = spacing.xs),
                        ) {
                            BasicText(
                                text = code,
                                style = typography.monoLabel.copy(
                                    color = if (active) colors.onSurface else colors.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }

            // No redundant '+' sign on positive balances
            val heroSign = if (heroFormatted.sign == MoneySign.NEGATIVE) "−" else ""
            val balanceLine = if (privacyHidden) {
                "${heroFormatted.symbol} ${DashboardLabels.MASKED_BALANCE}"
            } else {
                "$heroSign${heroFormatted.symbol} ${heroFormatted.amount}"
            }
            BasicText(
                text = balanceLine,
                modifier = Modifier.clickable {
                    displayCurrencyCode = when (displayCurrencyCode) {
                        "USD" -> "EUR"
                        "EUR" -> "USDT"
                        else -> "USD"
                    }
                },
                style = typography.display.copy(
                    fontSize = heroAmountFontSize,
                    color = colors.onSurface,
                ),
                maxLines = 1,
                softWrap = false,
            )

            // Monthly net flow delta + live reference rate line
            val netSign = when (netFormatted.sign) {
                MoneySign.POSITIVE -> "+"
                MoneySign.NEGATIVE -> "−"
                MoneySign.NONE -> ""
            }
            val netText = if (privacyHidden) {
                "MES ${DashboardLabels.MASKED_SHORT}"
            } else {
                "MES $netSign${netFormatted.symbol} ${netFormatted.amount}"
            }
            val rateCaption = when (displayCurrencyCode) {
                "EUR" -> "BCV € ${ratesStrip?.bcvEur ?: DashboardLabels.RATE_PLACEHOLDER}"
                "USDT" -> "P2P ₮ ${ratesStrip?.usdt ?: DashboardLabels.RATE_PLACEHOLDER}"
                else -> "BCV $ ${ratesStrip?.bcvUsd ?: DashboardLabels.RATE_PLACEHOLDER}"
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = netText,
                    style = typography.monoLabel.copy(
                        color = when (netFormatted.sign) {
                            MoneySign.POSITIVE -> semanticColors.income.fg
                            MoneySign.NEGATIVE -> semanticColors.expense.fg
                            MoneySign.NONE -> colors.onSurfaceVariant
                        },
                    ),
                )
                BasicText(
                    text = "·",
                    style = typography.monoLabel.copy(color = colors.onSurface3),
                )
                BasicText(
                    text = rateCaption,
                    modifier = Modifier.clickable(onClick = onOpenConverter),
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )
            }

            // Minimalist Nothing dot-matrix trend chart
            DotMatrixTrendChart(
                levels = trendLevels,
                activeColor = colors.onSurface,
                accentColor = colors.primary,
                inactiveColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.xs)
                    .height(trendChartHeight),
            )
        }

        // 2. "Mis balances": Horizontally scrollable native-currency cards (zero truncation)
        Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
            BasicText(
                text = DashboardLabels.MY_BALANCES,
                modifier = Modifier.padding(horizontal = spacing.xl),
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = spacing.xl),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                currencyBuckets.forEach { bucket ->
                    NativeBalanceCard(
                        bucket = bucket,
                        privacyHidden = privacyHidden,
                    )
                }
            }
        }

        // 3. Monthly Income & Expense tiles (clean, spacious, zero decorative dot bars)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xl),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            MonthlyFlowTile(
                title = DashboardLabels.MONTH_INCOME,
                icon = BiyuyoSemanticIcons.income,
                badgeBackground = colors.surfaceVariant,
                badgeTint = colors.onSurface,
                amountText = if (privacyHidden) {
                    "+${DashboardLabels.MASKED_SHORT}"
                } else {
                    "+${incomeFormatted.symbol} ${incomeFormatted.amount}"
                },
                amountColor = semanticColors.income.fg,
                modifier = Modifier.weight(1f),
            )

            MonthlyFlowTile(
                title = DashboardLabels.MONTH_EXPENSE,
                icon = BiyuyoSemanticIcons.expense,
                badgeBackground = semanticColors.expense.bg ?: colors.primarySoft,
                badgeTint = semanticColors.expense.fg,
                amountText = if (privacyHidden) {
                    "−${DashboardLabels.MASKED_SHORT}"
                } else {
                    "−${expenseFormatted.symbol} ${expenseFormatted.amount}"
                },
                amountColor = semanticColors.expense.fg,
                modifier = Modifier.weight(1f),
            )
        }

        // 4. Compact live-rates strip -> Converter
        LiveRatesStrip(
            ratesStrip = ratesStrip,
            onClick = onOpenConverter,
            modifier = Modifier.padding(horizontal = spacing.xl),
        )

        // 5. Recent movements with real category/note, account name, and timestamp
        if (home.recentEntries.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.xl),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BasicText(
                        text = DashboardLabels.RECENT_MOVEMENTS_TITLE,
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    BasicText(
                        text = DashboardLabels.SEE_ALL,
                        modifier = Modifier.clickable(onClick = onSeeAllTransactions),
                        style = typography.monoLabel.copy(color = colors.onSurface),
                    )
                }

                home.recentEntries.forEach { entry ->
                    DashboardEntryCard(
                        entry = entry,
                        semanticColors = semanticColors,
                        privacyHidden = privacyHidden,
                        onEntryClick = onEntryClick,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(dockClearance + spacing.xl))
    }
}

@Composable
private fun DotMatrixTrendChart(
    levels: List<Int>,
    activeColor: Color,
    accentColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    val rows = 5
    val cols = levels.size.coerceAtLeast(1)
    Canvas(modifier = modifier) {
        val radius = 2.6.dp.toPx()
        val stepX = if (cols > 1) (size.width - radius * 2) / (cols - 1) else 0f
        val stepY = if (rows > 1) (size.height - radius * 2) / (rows - 1) else 0f

        for (col in 0 until cols) {
            val activeLevel = levels[col].coerceIn(0, rows - 1)
            val isLatest = col == cols - 1
            for (row in 0 until rows) {
                val yIndexFromBottom = (rows - 1) - row
                val dotColor = when {
                    yIndexFromBottom == activeLevel && isLatest -> accentColor
                    yIndexFromBottom <= activeLevel -> activeColor
                    else -> inactiveColor
                }
                drawCircle(
                    color = dotColor,
                    radius = radius,
                    center = Offset(
                        x = radius + col * stepX,
                        y = radius + row * stepY,
                    ),
                )
            }
        }
    }
}

private data class NativeBalanceBucket(
    val title: String,
    val code: String,
    val amountText: String,
    val equivalentText: String?,
)

@Composable
private fun NativeBalanceCard(
    bucket: NativeBalanceBucket,
    privacyHidden: Boolean,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val style = LocalSurfaceStyle.current

    Column(
        modifier = Modifier
            .widthIn(min = balanceCardMinWidth)
            .then(style.surfaceModifier(BiyuyoTheme.shapes.formCard, SurfaceRole.Card))
            .padding(balanceCardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        BasicText(
            text = "${bucket.title.uppercase()} · ${bucket.code}",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            maxLines = 1,
        )
        BasicText(
            text = if (privacyHidden) DashboardLabels.MASKED_BALANCE else bucket.amountText,
            style = typography.display.copy(
                fontSize = balanceCardAmountFontSize,
                color = colors.onSurface,
            ),
            maxLines = 1,
            softWrap = false,
        )
        if (bucket.equivalentText != null) {
            BasicText(
                text = if (privacyHidden) "≈ ${DashboardLabels.MASKED_SHORT}" else bucket.equivalentText,
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MonthlyFlowTile(
    title: String,
    icon: ImageVector,
    badgeBackground: Color,
    badgeTint: Color,
    amountText: String,
    amountColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val style = LocalSurfaceStyle.current

    Column(
        modifier = modifier
            .then(style.surfaceModifier(BiyuyoTheme.shapes.formCard, SurfaceRole.Card))
            .padding(balanceCardPadding),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = title,
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .size(flowBadgeSize)
                    .background(badgeBackground, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(icon = icon, contentDescription = null, tint = badgeTint, size = 14.dp)
            }
        }

        BasicText(
            text = amountText,
            style = typography.display.copy(
                fontSize = flowAmountFontSize,
                color = amountColor,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LiveRatesStrip(
    ratesStrip: DashboardRatesStrip?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val style = LocalSurfaceStyle.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(BiyuyoTheme.shapes.formCard)
            .then(style.surfaceModifier(BiyuyoTheme.shapes.formCard, SurfaceRole.Card))
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RatePair(DashboardLabels.RATE_BCV, ratesStrip?.bcvUsd ?: DashboardLabels.RATE_PLACEHOLDER)
            RatePair(DashboardLabels.RATE_EUR, ratesStrip?.bcvEur ?: DashboardLabels.RATE_PLACEHOLDER)
            RatePair(DashboardLabels.RATE_USDT, ratesStrip?.usdt ?: DashboardLabels.RATE_PLACEHOLDER)
        }
        BiyuyoIcon(
            icon = PhosphorIcons.Regular.CaretRight,
            contentDescription = DashboardLabels.OPEN_CONVERTER,
            tint = colors.onSurfaceVariant,
            size = 16.dp,
        )
    }
}

@Composable
private fun RatePair(label: String, value: String) {
    val colors = BiyuyoTheme.colors
    val typography = BiyuyoTheme.typography
    Row(
        horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(text = label, style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        BasicText(
            text = value,
            style = typography.bodyStrong.copy(
                fontSize = rateStripValueFontSize,
                color = colors.onSurface,
            ),
        )
    }
}

@Composable
private fun DashboardEntryCard(
    entry: RecentEntry,
    semanticColors: BiyuyoSemanticColors,
    privacyHidden: Boolean,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val style = LocalSurfaceStyle.current
    val visuals = entryVisuals(entry.entryType, semanticColors)
    val formatted = MoneyDisplayFormatter.format(entry.amount)

    val badgeBg = when (entry.entryType) {
        EntryType.EXPENSE -> semanticColors.expense.bg ?: colors.primarySoft
        else -> colors.surfaceVariant
    }
    val badgeIconTint = when (entry.entryType) {
        EntryType.EXPENSE -> semanticColors.expense.fg
        EntryType.INCOME -> colors.onSurface
        else -> colors.onSurfaceVariant
    }

    val amountText = if (privacyHidden) {
        "${formatted.sign.glyph}${DashboardLabels.MASKED_SHORT}"
    } else {
        "${formatted.sign.glyph}${formatted.symbol} ${formatted.amount}"
    }

    val primaryTitle = entry.categoryName?.takeIf { it.isNotBlank() }
        ?: entry.payee?.trim()?.takeIf { it.isNotBlank() }
        ?: entry.note?.trim()?.takeIf { it.isNotBlank() }
        ?: DashboardLabels.entryTypeLabel(entry.entryType)

    val subtitleParts = buildList {
        val secondaryDetail = entry.note?.trim()?.takeIf { it.isNotBlank() && !it.equals(primaryTitle, ignoreCase = true) }
            ?: entry.payee?.trim()?.takeIf { it.isNotBlank() && !it.equals(primaryTitle, ignoreCase = true) }
        if (secondaryDetail != null) add(secondaryDetail)
        entry.accountName?.takeIf { it.isNotBlank() }?.let { add(it) }
        add(DashboardLabels.formatShortDateTime(entry.occurredAt))
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(dashboardEntryRowTestTag)
            .clip(BiyuyoTheme.shapes.formCard)
            .then(style.surfaceModifier(BiyuyoTheme.shapes.formCard, SurfaceRole.Card))
            .clickable { onEntryClick(entry.id) }
            .padding(horizontal = spacing.lg, vertical = spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(entryBadgeSize)
                .background(badgeBg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            BiyuyoIcon(icon = visuals.icon, contentDescription = null, tint = badgeIconTint, size = 16.dp)
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            BasicText(
                text = primaryTitle,
                style = typography.bodyStrong.copy(color = colors.onSurface),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(
                text = subtitleParts.joinToString(" · "),
                style = typography.caption.copy(color = colors.onSurfaceVariant),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        BasicText(
            text = amountText,
            style = typography.bodyStrong.copy(
                fontSize = rowAmountFontSize,
                color = visuals.tint,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun buildBalanceCards(
    accountBalances: List<AccountBalance>,
    bcvUsdRate: BigDecimal?,
): List<NativeBalanceBucket> {
    val specs = listOf(
        Triple(CurrencyCode("USD"), "Dólares", "USD"),
        Triple(CurrencyCode("VES"), "Bolívares", "VES"),
        Triple(CurrencyCode("USDT"), "Tether", "USDT"),
        Triple(CurrencyCode("EUR"), "Euros", "EUR"),
    )

    val result = mutableListOf<NativeBalanceBucket>()
    for ((code, title, shortCode) in specs) {
        val matching = accountBalances.filter { it.balance.currency == code }
        // Always show USD, VES, and USDT; show EUR only if accounts exist
        if (matching.isEmpty() && code.value == "EUR") continue

        val total = matching.fold(BigDecimal.ZERO) { acc, item -> acc + item.balance.amount }
        val formatted = MoneyDisplayFormatter.format(Money(total, code))
        val sign = if (formatted.sign == MoneySign.NEGATIVE) "−" else ""
        val equivalent = if (code.value == "VES" && bcvUsdRate != null && bcvUsdRate > BigDecimal.ZERO) {
            val usdEq = total.divide(bcvUsdRate, consolidationDecimalMode)
            val eqFmt = MoneyDisplayFormatter.format(Money(usdEq, CurrencyCode("USD")))
            val eqSign = if (eqFmt.sign == MoneySign.NEGATIVE) "−" else ""
            "≈ $eqSign${eqFmt.symbol} ${eqFmt.amount} BCV"
        } else {
            null
        }
        result += NativeBalanceBucket(
            title = title,
            code = shortCode,
            amountText = "$sign${formatted.symbol} ${formatted.amount}",
            equivalentText = equivalent,
        )
    }
    return result
}

private fun computeDotTrendLevels(
    recentEntries: List<RecentEntry>,
    currentBalance: BigDecimal,
): List<Int> {
    val points = 12
    if (recentEntries.isEmpty()) {
        val baseline = if (currentBalance > BigDecimal.ZERO) 2 else 0
        return List(points) { baseline }
    }
    // Reconstruct a stepped trajectory from recent entry signs/magnitudes
    val deltas = recentEntries.reversed().map { it.amount.amount }
    val series = mutableListOf<BigDecimal>()
    var running = BigDecimal.ZERO
    deltas.forEach { delta ->
        running += delta
        series += running
    }
    val padded = if (series.size >= points) {
        series.takeLast(points)
    } else {
        List(points - series.size) { BigDecimal.ZERO } + series
    }
    val min = padded.minOrNull() ?: BigDecimal.ZERO
    val max = padded.maxOrNull() ?: BigDecimal.ZERO
    val range = max - min
    if (range == BigDecimal.ZERO) return List(points) { 2 }

    val four = BigDecimal.fromInt(4)
    return padded.map { value ->
        val normalized = (value - min).divide(range, consolidationDecimalMode) * four
        normalized.intValue(exactRequired = false).coerceIn(0, 4)
    }
}

private fun computeConsolidatedBalance(
    accountBalances: List<AccountBalance>,
    reportingCurrency: CurrencyCode,
    ratesStrip: DashboardRatesStrip?,
    fallback: Money,
): Money {
    if (accountBalances.isEmpty()) return fallback
    val bcvUsd = ratesStrip?.bcvUsdRate?.takeIf { it > BigDecimal.ZERO }
    val bcvEur = ratesStrip?.bcvEurRate?.takeIf { it > BigDecimal.ZERO }
    val usdt = ratesStrip?.usdtRate?.takeIf { it > BigDecimal.ZERO }

    var sum = BigDecimal.ZERO
    for (account in accountBalances) {
        sum += convertAmountToCurrency(
            amount = account.balance.amount,
            from = account.balance.currency.value,
            to = reportingCurrency.value,
            bcvUsd = bcvUsd,
            bcvEur = bcvEur,
            usdt = usdt,
        )
    }
    return Money(sum, reportingCurrency)
}

private fun convertAmountToCurrency(
    amount: BigDecimal,
    from: String,
    to: String,
    bcvUsd: BigDecimal?,
    bcvEur: BigDecimal?,
    usdt: BigDecimal?,
): BigDecimal {
    if (from == to) return amount
    val fromVesRate = vesRateFor(from, bcvUsd, bcvEur, usdt) ?: return BigDecimal.ZERO
    val toVesRate = vesRateFor(to, bcvUsd, bcvEur, usdt) ?: return BigDecimal.ZERO
    if (toVesRate <= BigDecimal.ZERO) return BigDecimal.ZERO
    return (amount * fromVesRate).divide(toVesRate, consolidationDecimalMode)
}

private fun vesRateFor(
    currency: String,
    bcvUsd: BigDecimal?,
    bcvEur: BigDecimal?,
    usdt: BigDecimal?,
): BigDecimal? = when (currency) {
    "VES" -> BigDecimal.ONE
    "USD" -> bcvUsd?.takeIf { it > BigDecimal.ZERO }
    "EUR" -> bcvEur?.takeIf { it > BigDecimal.ZERO }
    "USDT" -> (usdt ?: bcvUsd)?.takeIf { it > BigDecimal.ZERO }
    else -> null
}
