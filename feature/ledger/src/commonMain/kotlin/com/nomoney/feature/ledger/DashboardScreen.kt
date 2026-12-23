package com.nomoney.feature.ledger

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowDownLeft
import com.adamglin.phosphoricons.regular.ArrowUpRight
import com.adamglin.phosphoricons.regular.ArrowsLeftRight
import com.adamglin.phosphoricons.regular.CaretDown
import com.adamglin.phosphoricons.regular.CaretRight
import com.adamglin.phosphoricons.regular.Copy
import com.adamglin.phosphoricons.regular.DeviceMobile
import com.adamglin.phosphoricons.regular.Eye
import com.adamglin.phosphoricons.regular.EyeSlash
import com.adamglin.phosphoricons.regular.MagnifyingGlass
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Trash
import com.adamglin.phosphoricons.regular.Wallet
import com.adamglin.phosphoricons.regular.X
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.color.NoMoneySemanticColors
import com.nomoney.designsystem.color.entitySwatchFor
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.dimension.emptyStateIconSize
import com.nomoney.designsystem.icon.entityIconFor
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.AlertLevel
import com.nomoney.ledger.domain.EntryType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.money.MoneySign
import com.nomoney.reporting.domain.AccountBalance
import com.nomoney.reporting.domain.DashboardHome
import com.nomoney.reporting.domain.RecentEntry
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.feedback.LocalPrivacyHidden
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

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

/** Calibrated header status dot matching the Nothing OS widgets (`6dp`). */
private val headerStatusDotSize: Dp = 6.dp

/** Active tab dot beneath borderless currency selectors (`4dp`, matching widgets). */
private val activeTabDotSize: Dp = 4.dp

/** Circular privacy toggle & converter hardware disc diameter (`34dp`). */
private val hardwareDiscSize: Dp = 34.dp

/** Generous editorial vertical gap between major sections on Home (`40dp`). */
private val homeSectionGap: Dp = 40.dp

/** Internal padding for Nothing instrument panels on Home (`20dp` per design spec). */
private val instrumentPanelPadding: Dp = 20.dp

/** Height of the minimalist dot-matrix trend chart beneath the hero balance. */
private val trendChartHeight: Dp = 42.dp

/** Height of vertical dotted ticks separating rate columns. */
private val rateTickHeight: Dp = 24.dp

private val heroAmountFontSize = 44.sp
private val flowAmountFontSize = 22.sp
private val balanceRowAmountFontSize = 14.sp
private val rowAmountFontSize = 14.sp
private val rateStripValueFontSize = 13.sp

private val consolidationDecimalMode = DecimalMode(
    decimalPrecision = 12,
    roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
)

/**
 * Nothing OS Home screen aligned 1:1 with the Converter & Quick Entry widgets:
 * - Minimal header: Signal Red status dot + Ndot57 brand/profile title + circular eye toggle.
 * - Borderless hero consolidated balance breathing on the dot-matrix canvas with borderless
 *   currency tabs (`USD` · `EUR` · `USDT` + red active dot), monthly net delta, and dot-matrix trend.
 * - Unified Balance & Flow instrument card: monthly income/expense split by a vertical dotted
 *   axis above native-currency rows (`USD`, `VES`, `USDT`, `EUR`) separated by dotted hairlines.
 * - Live rates instrument strip with dotted ticks + Signal Red circular `⇄` disc -> Converter.
 * - Single grouped Recent Movements panel with dotted hairlines (zero stacked card clutter).
 */
data class DashboardPagoMovilItem(
    val alias: String,
    val bank: String,
    val phone: String,
    val documentId: String,
) {
    fun formattedForShare(): String = buildString {
        appendLine(alias)
        appendLine("Banco: $bank")
        appendLine("Teléfono: $phone")
        append("Cédula/RIF: $documentId")
    }
}

data class DashboardBankDraftItem(
    val id: String,
    val bankName: String,
    val mode: String,
    val amount: String,
    val currency: String,
    val note: String? = null,
)

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onAddEntry: () -> Unit = {},
    onQuickAction: (mode: String) -> Unit = { onAddEntry() },
    onEntryClick: (String) -> Unit = {},
    onSeeAllTransactions: () -> Unit = {},
    onOpenConverter: () -> Unit = {},
    onOpenAccounts: (currencyCode: String?) -> Unit = {},
    onTogglePrivacy: () -> Unit = {},
    pagoMovilProfiles: List<DashboardPagoMovilItem> = emptyList(),
    onCopyText: (String) -> Unit = {},
    onOpenPendingDrafts: () -> Unit = {},
    pendingBankDrafts: List<DashboardBankDraftItem> = emptyList(),
    onConfirmBankDraft: (DashboardBankDraftItem) -> Unit = {},
    onDismissBankDraft: (String) -> Unit = {},
    ratesStrip: DashboardRatesStrip? = null,
    profiles: List<DashboardProfileOption> = emptyList(),
    activeProfileId: String? = null,
    onSelectProfile: (String?) -> Unit = {},
    onCreateProfile: (name: String, defaultCurrency: String) -> Unit = { _, _ -> },
    onArchiveProfile: (String) -> Unit = {},
) {
    var profileSheetOpen by remember { mutableStateOf(false) }
    var pagoMovilSheetOpen by remember { mutableStateOf(false) }
    var balanceDetailOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        when (state) {
            DashboardUiState.Loading -> Box(modifier = Modifier.fillMaxSize())
            DashboardUiState.Empty -> DashboardEmptyState(
                pendingCount = pendingBankDrafts.size,
                onOpenPendingDrafts = onOpenPendingDrafts,
                onAddEntry = onAddEntry,
                onOpenConverter = onOpenConverter,
                onTogglePrivacy = onTogglePrivacy,
                ratesStrip = ratesStrip,
                profiles = profiles,
                activeProfileId = activeProfileId,
                onOpenProfileSwitcher = { profileSheetOpen = true },
                modifier = Modifier.fillMaxSize(),
            )
            is DashboardUiState.Populated -> DashboardPopulatedState(
                home = state.home,
                onQuickAction = onQuickAction,
                onOpenPagoMovil = { pagoMovilSheetOpen = true },
                onOpenBalanceDetail = { balanceDetailOpen = true },
                onTogglePrivacy = onTogglePrivacy,
                pendingBankDrafts = pendingBankDrafts,
                onOpenPendingDrafts = onOpenPendingDrafts,
                onEntryClick = onEntryClick,
                onSeeAllTransactions = onSeeAllTransactions,
                onOpenConverter = onOpenConverter,
                onOpenAccounts = onOpenAccounts,
                ratesStrip = ratesStrip,
                profiles = profiles,
                activeProfileId = activeProfileId,
                onOpenProfileSwitcher = { profileSheetOpen = true },
                modifier = Modifier.fillMaxSize(),
            )
            DashboardUiState.Failed -> DashboardFailedState(onRetry = onRetry, modifier = Modifier.fillMaxSize())
        }

        NoMoneyBottomSheet(
            visible = pagoMovilSheetOpen,
            onDismiss = { pagoMovilSheetOpen = false },
        ) {
            PagoMovilQuickSheetContent(
                profiles = pagoMovilProfiles,
                onCopy = { text ->
                    onCopyText(text)
                    pagoMovilSheetOpen = false
                },
                onManageInConverter = {
                    pagoMovilSheetOpen = false
                    onOpenConverter()
                },
            )
        }

        val populatedHome = (state as? DashboardUiState.Populated)?.home
        NoMoneyBottomSheet(
            visible = balanceDetailOpen && populatedHome != null,
            onDismiss = { balanceDetailOpen = false },
        ) {
            if (populatedHome != null) {
                BalanceDetailSheetContent(
                    home = populatedHome,
                    ratesStrip = ratesStrip,
                    privacyHidden = LocalPrivacyHidden.current,
                    onOpenAccounts = {
                        balanceDetailOpen = false
                        onOpenAccounts(null)
                    },
                )
            }
        }

        NoMoneyBottomSheet(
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
    onSearchClick: (() -> Unit)? = null,
    profiles: List<DashboardProfileOption>,
    activeProfileId: String?,
    onOpenProfileSwitcher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val spacing = NoMoneyTheme.spacing

    val activeProfile = profiles.firstOrNull { it.id == activeProfileId }
    val titleText = when {
        profiles.isEmpty() -> DashboardLabels.BRAND_TITLE.uppercase()
        activeProfileId == null -> "TODOS"
        activeProfile != null -> activeProfile.name.uppercase()
        else -> DashboardLabels.BRAND_TITLE.uppercase()
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (profiles.isNotEmpty()) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenProfileSwitcher,
                        )
                    } else {
                        Modifier
                    },
                )
                .padding(vertical = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(headerStatusDotSize)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
            BasicText(
                text = titleText,
                style = typography.display.copy(
                    fontSize = 18.sp,
                    color = colors.onSurface,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (profiles.isNotEmpty()) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.CaretDown,
                    contentDescription = "Cambiar perfil",
                    tint = colors.onSurfaceVariant,
                    size = 14.dp,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onSearchClick != null) {
                Box(
                    modifier = Modifier
                        .size(hardwareDiscSize)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant.copy(alpha = 0.70f), CircleShape)
                        .clickable(onClick = onSearchClick),
                    contentAlignment = Alignment.Center,
                ) {
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.MagnifyingGlass,
                        contentDescription = "Buscar movimientos",
                        tint = colors.onSurface,
                        size = 16.dp,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(hardwareDiscSize)
                    .clip(CircleShape)
                    .background(if (privacyHidden) colors.primary else colors.surfaceVariant.copy(alpha = 0.70f), CircleShape)
                    .clickable(onClick = onTogglePrivacy),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = if (privacyHidden) PhosphorIcons.Regular.EyeSlash else PhosphorIcons.Regular.Eye,
                    contentDescription = DashboardLabels.TOGGLE_PRIVACY,
                    tint = if (privacyHidden) onColorFor(colors.primary) else colors.onSurface,
                    size = 16.dp,
                )
            }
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
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var creating by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var newCurrency by rememberSaveable { mutableStateOf("USD") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
                BasicText(
                    text = if (creating) "NUEVO PERFIL" else "PERFILES",
                    style = typography.display.copy(fontSize = 15.sp, color = colors.onSurface),
                )
            }
            Box(
                modifier = Modifier
                    .size(hardwareDiscSize)
                    .clip(CircleShape)
                    .background(if (creating) colors.surface3 else colors.primary, CircleShape)
                    .clickable { creating = !creating },
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = if (creating) PhosphorIcons.Regular.X else PhosphorIcons.Regular.Plus,
                    contentDescription = "Crear perfil",
                    tint = if (creating) colors.onSurface else onColorFor(colors.primary),
                    size = 15.dp,
                )
            }
        }

        NothingDottedHorizontalDivider()

        if (creating) {
            BasicTextField(
                value = newName,
                onValueChange = { newName = it },
                singleLine = true,
                cursorBrush = SolidColor(colors.primary),
                textStyle = typography.bodyStrong.copy(fontSize = 16.sp, color = colors.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = spacing.xs),
                decorationBox = { inner ->
                    if (newName.isEmpty()) {
                        BasicText(
                            text = "Ej. Negocio, Pareja, Viaje",
                            style = typography.body.copy(fontSize = 16.sp, color = colors.onSurface3),
                        )
                    }
                    inner()
                },
            )

            NothingDottedHorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("USD", "VES", "USDT", "EUR").forEach { code ->
                    val active = newCurrency == code
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { newCurrency = code },
                            )
                            .padding(vertical = spacing.xs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                    ) {
                        BasicText(
                            text = code,
                            style = typography.monoLabel.copy(
                                color = if (active) colors.onSurface else colors.onSurface3,
                            ),
                        )
                        if (active) {
                            Box(modifier = Modifier.size(activeTabDotSize).background(colors.primary, CircleShape))
                        } else {
                            Spacer(modifier = Modifier.size(activeTabDotSize))
                        }
                    }
                }
            }

            val valid = newName.trim().isNotEmpty()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(if (valid) colors.primary else colors.surfaceVariant, NoMoneyTheme.shapes.pill)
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
                    style = typography.monoLabel.copy(
                        color = if (valid) onColorFor(colors.primary) else colors.onSurface3,
                    ),
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                val allActive = activeProfileId == null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(null) }
                        .padding(vertical = spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = "Todos los perfiles",
                            style = typography.bodyStrong.copy(
                                color = if (allActive) colors.onSurface else colors.onSurfaceVariant,
                            ),
                        )
                        BasicText(
                            text = "CONSOLIDADO GLOBAL",
                            style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurface3),
                        )
                    }
                    if (allActive) {
                        Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
                    }
                }

                profiles.forEach { profile ->
                    NothingDottedHorizontalDivider()
                    val active = activeProfileId == profile.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(profile.id) }
                            .padding(vertical = spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            BasicText(
                                text = profile.name,
                                style = typography.bodyStrong.copy(
                                    color = if (active) colors.onSurface else colors.onSurfaceVariant,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            BasicText(
                                text = "MONEDA / ${profile.defaultCurrency}",
                                style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurface3),
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!profile.isDefault) {
                                NoMoneyIcon(
                                    icon = PhosphorIcons.Regular.Trash,
                                    contentDescription = "Archivar perfil",
                                    tint = colors.onSurfaceVariant,
                                    size = 16.dp,
                                    modifier = Modifier.clickable { onArchive(profile.id) },
                                )
                            }
                            if (active) {
                                Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
                            }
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
    pendingCount: Int,
    onOpenPendingDrafts: () -> Unit,
    onAddEntry: () -> Unit,
    onOpenConverter: () -> Unit,
    onTogglePrivacy: () -> Unit,
    ratesStrip: DashboardRatesStrip?,
    profiles: List<DashboardProfileOption>,
    activeProfileId: String?,
    onOpenProfileSwitcher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val style = LocalSurfaceStyle.current
    val privacyHidden = LocalPrivacyHidden.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(homeSectionGap),
    ) {
        DashboardHeader(
            privacyHidden = privacyHidden,
            onTogglePrivacy = onTogglePrivacy,
            profiles = profiles,
            activeProfileId = activeProfileId,
            onOpenProfileSwitcher = onOpenProfileSwitcher,
        )

        LiveRatesInstrumentStrip(ratesStrip = ratesStrip, onClick = onOpenConverter)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Card))
                .padding(spacing.xl),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NoMoneyIcon(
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

        PendingDraftsHomeSection(pendingCount = pendingCount, onOpen = onOpenPendingDrafts)
        Spacer(modifier = Modifier.height(dockClearance + spacing.xl))
    }
}

/** Nothing OS instrument entry at the bottom of Home leading to the pending-drafts logbook. */
@Composable
private fun PendingDraftsHomeSection(pendingCount: Int, onOpen: () -> Unit) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
                BasicText("GASTOS POR CONFIRMAR", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            }
            val countLabel = if (pendingCount == 1) "1 PENDIENTE" else "$pendingCount PENDIENTES"
            BasicText(
                text = countLabel,
                style = typography.monoLabel.copy(
                    color = if (pendingCount > 0) colors.primary else colors.onSurface3,
                ),
            )
        }
        NothingDottedHorizontalDivider()
        BasicText(
            "El total incluye todos los movimientos detectados, como gastos e ingresos.",
            style = typography.caption.copy(color = colors.onSurfaceVariant),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Card))
                .clickable(onClick = onOpen)
                .padding(horizontal = spacing.lg, vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(headerStatusDotSize)
                        .background(if (pendingCount > 0) colors.primary else colors.onSurface3, CircleShape),
                )
                BasicText(
                    text = "Ver gastos por confirmar",
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
            }
            NoMoneyIcon(
                icon = PhosphorIcons.Regular.CaretRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                size = 16.dp,
            )
        }
    }
}

@Composable
private fun DashboardFailedState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val typography = NoMoneyTheme.typography
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing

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
    onQuickAction: (mode: String) -> Unit,
    onOpenPagoMovil: () -> Unit,
    onOpenBalanceDetail: () -> Unit,
    onTogglePrivacy: () -> Unit,
    pendingBankDrafts: List<DashboardBankDraftItem>,
    onOpenPendingDrafts: () -> Unit,
    onEntryClick: (String) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenAccounts: (currencyCode: String?) -> Unit,
    ratesStrip: DashboardRatesStrip?,
    profiles: List<DashboardProfileOption>,
    activeProfileId: String?,
    onOpenProfileSwitcher: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = NoMoneyTheme.spacing
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current
    val privacyHidden = LocalPrivacyHidden.current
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

    val trendPoints = remember(home.recentEntries, consolidatedBalance, displayCurrencyCode, ratesStrip) {
        computeBalanceEvolution14Days(
            recentEntries = home.recentEntries,
            currentBalance = consolidatedBalance.amount,
            displayCurrency = displayCurrencyCode,
            ratesStrip = ratesStrip,
            today = home.summary.to,
        )
    }
    var selectedTrendIdx by rememberSaveable { mutableStateOf(-1) }
    val activeTrendIdx = if (selectedTrendIdx in trendPoints.indices) selectedTrendIdx else trendPoints.lastIndex
    val activeTrendPoint = trendPoints.getOrNull(activeTrendIdx)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(homeSectionGap),
    ) {
        DashboardHeader(
            privacyHidden = privacyHidden,
            onTogglePrivacy = onTogglePrivacy,
            onSearchClick = onSeeAllTransactions,
            profiles = profiles,
            activeProfileId = activeProfileId,
            onOpenProfileSwitcher = onOpenProfileSwitcher,
        )

        // Low-balance alerts panel (BalanceAlertService)
        if (home.lowBalanceAlerts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.card)
                    .background(colors.surface.copy(alpha = 0.40f), NoMoneyTheme.shapes.card)
                    .padding(instrumentPanelPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
                    BasicText(
                        text = "ALERTA DE SALDO MÍNIMO",
                        style = typography.monoLabel.copy(color = colors.primary),
                    )
                }
                home.lowBalanceAlerts.forEachIndexed { idx, alert ->
                    if (idx > 0) NothingDottedHorizontalDivider()
                    val currentFmt = MoneyDisplayFormatter.format(alert.currentBalance)
                    val minFmt = MoneyDisplayFormatter.format(alert.minimumBalance)
                    val statusLabel = if (alert.level == AlertLevel.CRITICAL) "POR DEBAJO" else "CERCA"
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = spacing.xs),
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
                                text = "MÍN ${minFmt.symbol} ${minFmt.amount} · $statusLabel",
                                style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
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
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "BALANCE / $monthTag",
                    style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
                )
                // Borderless Nothing currency tabs with Signal Red active dot underneath (matches widgets)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("USD", "EUR", "USDT").forEach { code ->
                        val active = displayCurrencyCode == code
                        Column(
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { displayCurrencyCode = code },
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
                                Box(modifier = Modifier.size(activeTabDotSize).background(colors.primary, CircleShape))
                            } else {
                                Spacer(modifier = Modifier.size(activeTabDotSize))
                            }
                        }
                    }
                }
            }

            val heroSign = if (heroFormatted.sign == MoneySign.NEGATIVE) "−" else ""
            val balanceLine = if (privacyHidden) {
                "${heroFormatted.symbol} ${DashboardLabels.MASKED_BALANCE}"
            } else {
                "$heroSign${heroFormatted.symbol} ${heroFormatted.amount}"
            }
            BasicText(
                text = balanceLine,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenBalanceDetail,
                ),
                style = typography.display.copy(
                    fontSize = heroAmountFontSize,
                    color = colors.onSurface,
                ),
                maxLines = 1,
                softWrap = false,
            )

            // Monthly net flow delta + live reference rate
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

            // Labeled, interactive 14-day balance evolution dot-matrix chart
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = spacing.xs),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "EVOLUCIÓN · 14 DÍAS",
                        style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurfaceVariant),
                    )
                    if (activeTrendPoint != null) {
                        val ptFmt = MoneyDisplayFormatter.format(Money(activeTrendPoint.balance, displayCurrency))
                        val ptSign = if (ptFmt.sign == MoneySign.NEGATIVE) "−" else ""
                        val dateTag = if (activeTrendIdx == trendPoints.lastIndex) "HOY" else formatShortDayMonth(activeTrendPoint.date)
                        val valueTag = if (privacyHidden) {
                            "${ptFmt.symbol} ${DashboardLabels.MASKED_SHORT}"
                        } else {
                            "$ptSign${ptFmt.symbol} ${ptFmt.amount}"
                        }
                        BasicText(
                            text = "$dateTag · $valueTag",
                            style = typography.monoLabel.copy(
                                fontSize = 9.5.sp,
                                color = if (selectedTrendIdx in trendPoints.indices) colors.primary else colors.onSurface,
                            ),
                            maxLines = 1,
                        )
                    }
                }

                DotMatrixTrendChart(
                    levels = trendPoints.map { it.level },
                    selectedIndex = activeTrendIdx,
                    activeColor = colors.onSurface,
                    accentColor = colors.primary,
                    inactiveColor = colors.surface3,
                    onSelectColumn = { idx ->
                        selectedTrendIdx = if (selectedTrendIdx == idx) -1 else idx
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trendChartHeight),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val startLabel = trendPoints.firstOrNull()?.let { formatShortDayMonth(it.date) } ?: "HACE 14D"
                    BasicText(
                        text = startLabel,
                        style = typography.monoLabel.copy(fontSize = 8.5.sp, color = colors.onSurface3),
                    )
                    BasicText(
                        text = "HOY",
                        style = typography.monoLabel.copy(
                            fontSize = 8.5.sp,
                            color = if (activeTrendIdx == trendPoints.lastIndex) colors.primary else colors.onSurface3,
                        ),
                    )
                }
            }
        }

        // 2. Monthly Flow translucent 80% card (Income | dotted vertical axis | Expense)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.card)
                .background(colors.surface.copy(alpha = 0.40f), NoMoneyTheme.shapes.card)
                .padding(instrumentPanelPadding)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                BasicText(
                    text = DashboardLabels.MONTH_INCOME,
                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                    maxLines = 1,
                )
                BasicText(
                    text = if (privacyHidden) {
                        "+${DashboardLabels.MASKED_SHORT}"
                    } else {
                        "+${incomeFormatted.symbol} ${incomeFormatted.amount}"
                    },
                    style = typography.display.copy(
                        fontSize = flowAmountFontSize,
                        color = semanticColors.income.fg,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            NothingDottedVerticalDivider(
                modifier = Modifier
                    .padding(horizontal = spacing.md)
                    .fillMaxHeight(),
            )

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                BasicText(
                    text = DashboardLabels.MONTH_EXPENSE,
                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
                    maxLines = 1,
                )
                BasicText(
                    text = if (privacyHidden) {
                        "−${DashboardLabels.MASKED_SHORT}"
                    } else {
                        "−${expenseFormatted.symbol} ${expenseFormatted.amount}"
                    },
                    style = typography.display.copy(
                        fontSize = flowAmountFontSize,
                        color = semanticColors.expense.fg,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // 2b. Clickable "MIS BALANCES" translucent 80% card grouped by currency -> opens Cuentas filtered
        if (currencyBuckets.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
                        BasicText(
                            text = "MIS BALANCES",
                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        )
                    }
                    BasicText(
                        text = "VER CUENTAS ›",
                        modifier = Modifier.clickable { onOpenAccounts(null) },
                        style = typography.monoLabel.copy(color = colors.onSurface),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(NoMoneyTheme.shapes.card)
                        .background(colors.surface.copy(alpha = 0.40f), NoMoneyTheme.shapes.card)
                        .padding(horizontal = instrumentPanelPadding, vertical = spacing.sm),
                ) {
                    currencyBuckets.forEachIndexed { idx, bucket ->
                        if (idx > 0) NothingDottedHorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAccounts(bucket.code) }
                                .padding(vertical = spacing.md),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(
                                    text = "${bucket.title} · ${bucket.code}",
                                    style = typography.bodyStrong.copy(color = colors.onSurface),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val subLine = buildString {
                                    append(if (bucket.accountCount == 1) "1 cuenta" else "${bucket.accountCount} cuentas")
                                    if (bucket.equivalentText != null) {
                                        append(" · ")
                                        append(if (privacyHidden) "≈ ${DashboardLabels.MASKED_SHORT}" else bucket.equivalentText)
                                    }
                                }
                                BasicText(
                                    text = subLine,
                                    style = typography.monoLabel.copy(
                                        fontSize = 9.sp,
                                        color = colors.onSurfaceVariant,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = if (privacyHidden) DashboardLabels.MASKED_BALANCE else bucket.amountText,
                                    style = typography.display.copy(
                                        fontSize = 16.sp,
                                        color = colors.onSurface,
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                BasicText(
                                    text = "›",
                                    style = typography.monoLabel.copy(color = colors.onSurface3),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Live Rates translucent 80% card with Signal Red circular swap disc -> Converter
        LiveRatesInstrumentStrip(
            ratesStrip = ratesStrip,
            onClick = onOpenConverter,
        )

        // 4. Recent Movements translucent 80% card separated by dotted hairlines
        if (home.recentEntries.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
                        BasicText(
                            text = DashboardLabels.RECENT_MOVEMENTS_TITLE,
                            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                        )
                    }
                    BasicText(
                        text = "${DashboardLabels.SEE_ALL} ›",
                        modifier = Modifier.clickable(onClick = onSeeAllTransactions),
                        style = typography.monoLabel.copy(color = colors.onSurface),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(NoMoneyTheme.shapes.card)
                        .background(colors.surface.copy(alpha = 0.40f), NoMoneyTheme.shapes.card)
                        .padding(horizontal = instrumentPanelPadding, vertical = spacing.sm),
                ) {
                    home.recentEntries.forEachIndexed { idx, entry ->
                        if (idx > 0) NothingDottedHorizontalDivider()
                        DashboardEntryRow(
                            entry = entry,
                            semanticColors = semanticColors,
                            privacyHidden = privacyHidden,
                            onEntryClick = onEntryClick,
                        )
                    }
                }
            }
        }

        PendingDraftsHomeSection(pendingCount = pendingBankDrafts.size, onOpen = onOpenPendingDrafts)
        Spacer(modifier = Modifier.height(dockClearance + spacing.xl))
    }
}

@Composable
private fun DotMatrixTrendChart(
    levels: List<Int>,
    selectedIndex: Int,
    activeColor: Color,
    accentColor: Color,
    inactiveColor: Color,
    onSelectColumn: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = 5
    val cols = levels.size.coerceAtLeast(1)
    Canvas(
        modifier = modifier.pointerInput(cols) {
            detectTapGestures { offset ->
                if (size.width > 0 && cols > 0) {
                    val col = ((offset.x / size.width) * cols).toInt().coerceIn(0, cols - 1)
                    onSelectColumn(col)
                }
            }
        },
    ) {
        val radius = 2.4.dp.toPx()
        val stepX = if (cols > 1) (size.width - radius * 2) / (cols - 1) else 0f
        val stepY = if (rows > 1) (size.height - radius * 2) / (rows - 1) else 0f

        for (col in 0 until cols) {
            val activeLevel = levels[col].coerceIn(0, rows - 1)
            val isHighlighted = col == selectedIndex
            for (row in 0 until rows) {
                val yIndexFromBottom = (rows - 1) - row
                val dotColor = when {
                    yIndexFromBottom <= activeLevel && isHighlighted -> accentColor
                    yIndexFromBottom <= activeLevel -> activeColor
                    else -> inactiveColor
                }
                drawCircle(
                    color = dotColor,
                    radius = if (yIndexFromBottom == activeLevel && isHighlighted) radius * 1.25f else radius,
                    center = Offset(
                        x = radius + col * stepX,
                        y = radius + row * stepY,
                    ),
                )
            }
        }
    }
}

private data class BalanceTrendPoint(
    val date: LocalDate,
    val balance: BigDecimal,
    val level: Int,
)

private data class NativeBalanceBucket(
    val title: String,
    val code: String,
    val accountCount: Int,
    val amountText: String,
    val equivalentText: String?,
)

@Composable
private fun LiveRatesInstrumentStrip(
    ratesStrip: DashboardRatesStrip?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.size(headerStatusDotSize).background(colors.primary, CircleShape))
            BasicText(
                text = "TASAS EN VIVO",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.card)
                .background(colors.surface.copy(alpha = 0.40f), NoMoneyTheme.shapes.card)
                .clickable(onClick = onClick)
                .padding(horizontal = instrumentPanelPadding, vertical = spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RateColumn(DashboardLabels.RATE_BCV, ratesStrip?.bcvUsd ?: DashboardLabels.RATE_PLACEHOLDER)
                NothingDottedVerticalDivider(modifier = Modifier.height(rateTickHeight))
                RateColumn(DashboardLabels.RATE_EUR, ratesStrip?.bcvEur ?: DashboardLabels.RATE_PLACEHOLDER)
                NothingDottedVerticalDivider(modifier = Modifier.height(rateTickHeight))
                RateColumn(DashboardLabels.RATE_USDT, ratesStrip?.usdt ?: DashboardLabels.RATE_PLACEHOLDER)
            }
            Spacer(modifier = Modifier.width(spacing.md))
            Box(
                modifier = Modifier
                    .size(hardwareDiscSize)
                    .clip(CircleShape)
                    .background(colors.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                NoMoneyIcon(
                    icon = PhosphorIcons.Regular.ArrowsLeftRight,
                    contentDescription = DashboardLabels.OPEN_CONVERTER,
                    tint = onColorFor(colors.primary),
                    size = 15.dp,
                )
            }
        }
    }
}

@Composable
private fun RateColumn(label: String, value: String) {
    val colors = NoMoneyTheme.colors
    val typography = NoMoneyTheme.typography
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        BasicText(
            text = label,
            style = typography.monoLabel.copy(fontSize = 8.5.sp, color = colors.onSurfaceVariant),
        )
        BasicText(
            text = value,
            style = typography.bodyStrong.copy(
                fontSize = rateStripValueFontSize,
                color = colors.onSurface,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun DashboardEntryRow(
    entry: RecentEntry,
    semanticColors: NoMoneySemanticColors,
    privacyHidden: Boolean,
    onEntryClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val visuals = entryVisuals(entry.entryType, semanticColors)
    val formatted = MoneyDisplayFormatter.format(entry.amount)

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

    val rowIcon = if (entry.categoryIcon != null) entityIconFor(entry.categoryIcon) else visuals.icon
    val rowIconTint = entry.categoryColor?.let(::entitySwatchFor)?.swatch ?: when (entry.entryType) {
        EntryType.EXPENSE -> colors.primary
        EntryType.INCOME -> semanticColors.income.fg
        else -> colors.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag(dashboardEntryRowTestTag)
            .clickable { onEntryClick(entry.id) }
            .padding(vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        NoMoneyIcon(
            icon = rowIcon,
            contentDescription = null,
            tint = rowIconTint,
            size = 18.dp,
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
        if (matching.isEmpty()) continue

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
            accountCount = matching.size,
            amountText = "$sign${formatted.symbol} ${formatted.amount}",
            equivalentText = equivalent,
        )
    }
    return result
}

private fun computeBalanceEvolution14Days(
    recentEntries: List<RecentEntry>,
    currentBalance: BigDecimal,
    displayCurrency: String,
    ratesStrip: DashboardRatesStrip?,
    today: LocalDate,
): List<BalanceTrendPoint> {
    val daysCount = 14
    val tz = TimeZone.currentSystemDefault()
    val bcvUsd = ratesStrip?.bcvUsdRate?.takeIf { it > BigDecimal.ZERO }
    val bcvEur = ratesStrip?.bcvEurRate?.takeIf { it > BigDecimal.ZERO }
    val usdt = ratesStrip?.usdtRate?.takeIf { it > BigDecimal.ZERO }

    // Aggregate signed daily deltas converted into displayCurrency
    val dailyDeltas = mutableMapOf<LocalDate, BigDecimal>()
    for (entry in recentEntries) {
        if (entry.entryType == EntryType.TRANSFER) continue
        val day = entry.occurredAt.toLocalDateTime(tz).date
        val converted = convertAmountToCurrency(
            amount = entry.amount.amount,
            from = entry.amount.currency.value,
            to = displayCurrency,
            bcvUsd = bcvUsd,
            bcvEur = bcvEur,
            usdt = usdt,
        )
        dailyDeltas[day] = (dailyDeltas[day] ?: BigDecimal.ZERO) + converted
    }

    val dates = List(daysCount) { idx ->
        today.minus(daysCount - 1 - idx, DateTimeUnit.DAY)
    }
    val balances = MutableList(daysCount) { BigDecimal.ZERO }
    var running = currentBalance
    for (i in daysCount - 1 downTo 0) {
        balances[i] = running
        val delta = dailyDeltas[dates[i]] ?: BigDecimal.ZERO
        running -= delta
    }

    val min = balances.minOrNull() ?: BigDecimal.ZERO
    val max = balances.maxOrNull() ?: BigDecimal.ZERO
    val range = max - min
    val four = BigDecimal.fromInt(4)

    return dates.mapIndexed { idx, date ->
        val value = balances[idx]
        val level = if (range == BigDecimal.ZERO) {
            if (value > BigDecimal.ZERO) 2 else 0
        } else {
            val normalized = (value - min).divide(range, consolidationDecimalMode) * four
            normalized.intValue(exactRequired = false).coerceIn(0, 4)
        }
        BalanceTrendPoint(date = date, balance = value, level = level)
    }
}

private fun formatShortDayMonth(date: LocalDate): String {
    val months = listOf("ENE", "FEB", "MAR", "ABR", "MAY", "JUN", "JUL", "AGO", "SEP", "OCT", "NOV", "DIC")
    val m = months.getOrElse(date.month.ordinal) { "" }
    return "${date.day} $m"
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

@Composable
private fun QuickHomeActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(
        modifier = modifier
            .clip(NoMoneyTheme.shapes.card)
            .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.card)
            .clickable(onClick = onClick)
            .padding(vertical = spacing.sm, horizontal = spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NoMoneyIcon(
            icon = icon,
            contentDescription = label,
            tint = accent,
            size = 18.dp,
        )
        BasicText(
            text = label,
            style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurface),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PagoMovilQuickSheetContent(
    profiles: List<DashboardPagoMovilItem>,
    onCopy: (String) -> Unit,
    onManageInConverter: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(
            text = "MIS DATOS DE PAGO MÓVIL",
            style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
        )
        if (profiles.isEmpty()) {
            BasicText(
                text = "Aún no tienes perfiles de Pago Móvil guardados. Agrégalos desde el Conversor para copiarlos en 1 toque.",
                style = typography.body.copy(color = colors.onSurfaceVariant),
            )
            FilledButton(
                label = "Ir al Conversor",
                onClick = onManageInConverter,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            profiles.forEachIndexed { idx, profile ->
                if (idx > 0) NothingDottedHorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCopy(profile.formattedForShare()) }
                        .padding(vertical = spacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        BasicText(
                            text = profile.alias,
                            style = typography.bodyStrong.copy(color = colors.onSurface),
                        )
                        BasicText(
                            text = "${profile.bank} · ${profile.phone} · ${profile.documentId}",
                            style = typography.caption.copy(color = colors.onSurfaceVariant),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    NoMoneyIcon(
                        icon = PhosphorIcons.Regular.Copy,
                        contentDescription = "Copiar datos",
                        tint = colors.primary,
                        size = 18.dp,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun BalanceDetailSheetContent(
    home: DashboardHome,
    ratesStrip: DashboardRatesStrip?,
    privacyHidden: Boolean,
    onOpenAccounts: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(
            text = "DETALLE DEL BALANCE",
            style = typography.display.copy(fontSize = 16.sp, color = colors.onSurface),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("USD", "EUR", "USDT").forEach { code ->
                val consolidated = computeConsolidatedBalance(
                    accountBalances = home.summary.accountBalances,
                    reportingCurrency = CurrencyCode(code),
                    ratesStrip = ratesStrip,
                    fallback = home.summary.totalBalance,
                )
                val fmt = MoneyDisplayFormatter.format(consolidated)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(text = code, style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant))
                    BasicText(
                        text = if (privacyHidden) "${fmt.symbol} •••" else "${fmt.symbol} ${fmt.amount}",
                        style = typography.bodyStrong.copy(color = colors.onSurface),
                    )
                }
            }
        }
        NothingDottedHorizontalDivider()
        BasicText(
            text = "CUENTAS INCLUIDAS (${home.summary.accountBalances.size})",
            style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurfaceVariant),
        )
        home.summary.accountBalances.forEachIndexed { idx, ab ->
            if (idx > 0) NothingDottedHorizontalDivider()
            val fmt = MoneyDisplayFormatter.format(ab.balance)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = ab.accountName,
                    style = typography.body.copy(color = colors.onSurface),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = if (privacyHidden) "${fmt.symbol} •••" else "${fmt.symbol} ${fmt.amount}",
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                )
            }
        }
        if (ratesStrip != null) {
            NothingDottedHorizontalDivider()
            BasicText(
                text = "TASAS: BCV $ ${ratesStrip.bcvUsd} · EUR € ${ratesStrip.bcvEur} · USDT ₮ ${ratesStrip.usdt}",
                style = typography.monoLabel.copy(fontSize = 9.5.sp, color = colors.onSurface3),
            )
        }
        FilledButton(
            label = "Administrar cuentas",
            onClick = onOpenAccounts,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(dockClearance))
    }
}
