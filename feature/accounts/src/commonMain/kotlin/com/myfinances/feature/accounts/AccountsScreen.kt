package com.myfinances.feature.accounts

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.ArrowsDownUp
import com.adamglin.phosphoricons.regular.ArrowsLeftRight
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.CreditCard
import com.adamglin.phosphoricons.regular.CurrencyBtc
import com.adamglin.phosphoricons.regular.Money
import com.adamglin.phosphoricons.regular.PiggyBank
import com.adamglin.phosphoricons.regular.Plus
import com.adamglin.phosphoricons.regular.Sliders
import com.adamglin.phosphoricons.regular.Star
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.LocalSurfaceStyle
import com.myfinances.designsystem.dimension.dockClearance
import com.myfinances.designsystem.surface.SurfaceRole
import com.myfinances.ledger.domain.Account
import com.myfinances.ledger.domain.AccountType
import com.myfinances.ledger.domain.AlertLevel
import com.myfinances.ledger.domain.Profile
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.money.MoneyDisplayFormatter
import com.myfinances.money.MoneySign
import com.myfinances.ui.color.onColorFor
import com.myfinances.ui.icon.BiyuyoIcon
import com.myfinances.ui.modal.BiyuyoBottomSheet
import org.koin.compose.viewmodel.koinViewModel

private val headerCircleSize: Dp = 38.dp
private val rowIconCircleSize: Dp = 40.dp
private val distributionBarHeight: Dp = 8.dp
private val heroTotalFontSize = 34.sp
private val rowBalanceFontSize = 20.sp
private val eqDecimalMode = DecimalMode(decimalPrecision = 10, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)

private enum class AccountsSheet { None, Create, Transfer, Reconcile, Edit }

private enum class AccountsCurrencyFilter(val label: String, val code: String?) {
    ALL("Todas", null),
    VES("Bs. VES", "VES"),
    USD("$ USD", "USD"),
    USDT("₮ USDT", "USDT"),
}

private enum class AccountsSortOrder(val label: String) {
    FAVORITE("Favorita"),
    BALANCE_DESC("Mayor saldo"),
    NAME_ASC("Nombre A–Z"),
}

enum class VisualAccountKind(val label: String, val domainType: AccountType) {
    CASH("Efectivo", AccountType.CASH),
    BANK("Banco", AccountType.BANK),
    WALLET("Wallet / Crypto", AccountType.BANK),
    SAVINGS("Ahorro", AccountType.SAVINGS),
}

@Composable
fun AccountsRoute(
    bcvUsdRate: BigDecimal? = null,
    bcvEurRate: BigDecimal? = null,
    usdtRate: BigDecimal? = null,
    favoriteAccountId: String? = null,
    onToggleFavorite: (String) -> Unit = {},
    walletAccountIds: Set<String> = emptySet(),
    onSetAccountWalletFlag: (accountId: String, isWallet: Boolean) -> Unit = { _, _ -> },
    onMutated: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AccountsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AccountsScreen(
        state = state,
        bcvUsdRate = bcvUsdRate,
        bcvEurRate = bcvEurRate,
        usdtRate = usdtRate,
        favoriteAccountId = favoriteAccountId,
        walletAccountIds = walletAccountIds,
        onToggleFavorite = onToggleFavorite,
        onCreateAccount = { name, visualKind, currency, opening, profileId, alertEnabled, minBalance ->
            viewModel.createAccount(
                name = name,
                type = visualKind.domainType,
                currencyCode = currency,
                openingBalanceRaw = opening,
                profileId = profileId,
                alertEnabled = alertEnabled,
                minimumBalanceRaw = minBalance,
                onSuccess = onMutated,
            )
        },
        onEditAccount = { accountId, name, visualKind, profileId, alertEnabled, minBalance ->
            onSetAccountWalletFlag(accountId, visualKind == VisualAccountKind.WALLET)
            viewModel.editAccount(
                accountId = accountId,
                name = name,
                type = visualKind.domainType,
                profileId = profileId,
                alertEnabled = alertEnabled,
                minimumBalanceRaw = minBalance,
                onSuccess = onMutated,
            )
        },
        onArchiveAccount = { accountId ->
            viewModel.archiveAccount(accountId, onSuccess = onMutated)
        },
        onTransfer = { fromId, toId, amount, destAmount, note ->
            viewModel.transfer(fromId, toId, amount, destAmount, note, onSuccess = onMutated)
        },
        onReconcile = { accountId, realBalance ->
            viewModel.reconcile(accountId, realBalance, onSuccess = onMutated)
        },
        onDismissMessage = viewModel::clearBanner,
        modifier = modifier,
    )
}

@Composable
fun AccountsScreen(
    state: AccountsUiState,
    bcvUsdRate: BigDecimal?,
    bcvEurRate: BigDecimal? = null,
    usdtRate: BigDecimal? = null,
    favoriteAccountId: String? = null,
    walletAccountIds: Set<String> = emptySet(),
    onToggleFavorite: (String) -> Unit = {},
    onCreateAccount: (
        name: String,
        visualKind: VisualAccountKind,
        currency: String,
        openingBalance: String,
        profileId: String?,
        alertEnabled: Boolean,
        minimumBalance: String,
    ) -> Unit,
    onEditAccount: (
        accountId: String,
        name: String,
        visualKind: VisualAccountKind,
        profileId: String?,
        alertEnabled: Boolean,
        minimumBalance: String,
    ) -> Unit,
    onArchiveAccount: (accountId: String) -> Unit,
    onTransfer: (fromId: String, toId: String, amount: String, destAmount: String?, note: String?) -> Unit,
    onReconcile: (accountId: String, realBalance: String) -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val semanticColors = BiyuyoTheme.semanticColors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val style = LocalSurfaceStyle.current

    var activeSheet by remember { mutableStateOf(AccountsSheet.None) }
    var editingAccount by remember { mutableStateOf<AccountBalanceItem?>(null) }
    var currencyFilter by rememberSaveable { mutableStateOf(AccountsCurrencyFilter.ALL) }
    var sortOrder by rememberSaveable { mutableStateOf(AccountsSortOrder.FAVORITE) }
    var displayCurrencyCode by rememberSaveable { mutableStateOf("USD") }

    val filteredAccounts = remember(state.accounts, currencyFilter, sortOrder, favoriteAccountId, bcvUsdRate, bcvEurRate, usdtRate) {
        val matching = if (currencyFilter.code == null) {
            state.accounts
        } else {
            state.accounts.filter { it.account.currency.value == currencyFilter.code }
        }
        when (sortOrder) {
            AccountsSortOrder.FAVORITE -> matching.sortedWith(
                compareByDescending<AccountBalanceItem> { it.account.id == favoriteAccountId }
                    .thenBy { it.account.name.lowercase() },
            )
            AccountsSortOrder.BALANCE_DESC -> matching.sortedByDescending { item ->
                convertAccountAmount(
                    amount = item.balance.amount,
                    from = item.account.currency.value,
                    to = "USD",
                    bcvUsdRate = bcvUsdRate,
                    bcvEurRate = bcvEurRate,
                    usdtRate = usdtRate,
                )
            }
            AccountsSortOrder.NAME_ASC -> matching.sortedBy { it.account.name.lowercase() }
        }
    }

    val totalInDisplay = remember(state.accounts, displayCurrencyCode, bcvUsdRate, bcvEurRate, usdtRate) {
        val sum = state.accounts.fold(BigDecimal.ZERO) { acc, item ->
            acc + convertAccountAmount(
                amount = item.balance.amount,
                from = item.account.currency.value,
                to = displayCurrencyCode,
                bcvUsdRate = bcvUsdRate,
                bcvEurRate = bcvEurRate,
                usdtRate = usdtRate,
            )
        }
        Money(sum, CurrencyCode(displayCurrencyCode))
    }

    val distributionSegments = remember(state.accounts, bcvUsdRate, bcvEurRate, usdtRate) {
        val usdValues = state.accounts.map { item ->
            val usd = convertAccountAmount(
                amount = item.balance.amount,
                from = item.account.currency.value,
                to = "USD",
                bcvUsdRate = bcvUsdRate,
                bcvEurRate = bcvEurRate,
                usdtRate = usdtRate,
            )
            item to if (usd > BigDecimal.ZERO) usd else BigDecimal.ZERO
        }.filter { it.second > BigDecimal.ZERO }
            .sortedByDescending { it.second }
        val total = usdValues.fold(BigDecimal.ZERO) { acc, pair -> acc + pair.second }
        if (total <= BigDecimal.ZERO) {
            emptyList()
        } else {
            usdValues.take(4).map { (item, value) ->
                val fraction = value.divide(total, eqDecimalMode).floatValue(exactRequired = false).coerceIn(0.05f, 1f)
                item.account.currency.value to fraction
            }
        }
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
            // Header: Title Case "Cuentas" + circular `+` button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "Cuentas",
                    style = typography.headline.copy(color = colors.onSurface),
                )
                Box(
                    modifier = Modifier
                        .size(headerCircleSize)
                        .clip(CircleShape)
                        .then(style.surfaceModifier(CircleShape, SurfaceRole.Button, tint = colors.surfaceVariant))
                        .clickable {
                            onDismissMessage()
                            activeSheet = AccountsSheet.Create
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BiyuyoIcon(
                        icon = PhosphorIcons.Regular.Plus,
                        contentDescription = "Agregar cuenta",
                        tint = colors.onSurface,
                        size = 18.dp,
                    )
                }
            }

            // Borderless total balance header + display currency toggle + segmented distribution bar
            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "BALANCE TOTAL",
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

                val totalFmt = MoneyDisplayFormatter.format(totalInDisplay)
                val totalSign = if (totalFmt.sign == MoneySign.NEGATIVE) "−" else ""
                BasicText(
                    text = "$totalSign${totalFmt.symbol} ${totalFmt.amount}",
                    style = typography.display.copy(fontSize = heroTotalFontSize, color = colors.onSurface),
                    maxLines = 1,
                )

                // Minimalist Nothing segmented distribution bar
                if (distributionSegments.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(distributionBarHeight),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val segmentPalette = listOf(
                            colors.primary,
                            colors.onSurface,
                            colors.onSurfaceVariant,
                            colors.surface3,
                        )
                        distributionSegments.forEachIndexed { idx, (_, weight) ->
                            Box(
                                modifier = Modifier
                                    .weight(weight)
                                    .height(distributionBarHeight)
                                    .background(
                                        segmentPalette[idx % segmentPalette.size],
                                        BiyuyoTheme.shapes.pill,
                                    ),
                            )
                        }
                    }
                }
            }

            // Currency filter tabs: Todas | Bs. VES | $ USD | ₮ USDT
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                AccountsCurrencyFilter.entries.forEach { filter ->
                    NothingSelectablePill(
                        label = filter.label,
                        selected = currencyFilter == filter,
                        onClick = { currencyFilter = filter },
                    )
                }
            }

            // Discreet action bar: Transferir · Ajustar · Ordenar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                DiscreetActionPill(
                    label = "Transferir",
                    icon = PhosphorIcons.Regular.ArrowsLeftRight,
                    enabled = state.accounts.size >= 2,
                    onClick = {
                        onDismissMessage()
                        activeSheet = AccountsSheet.Transfer
                    },
                    modifier = Modifier.weight(1f),
                )
                DiscreetActionPill(
                    label = "Ajustar",
                    icon = PhosphorIcons.Regular.Sliders,
                    enabled = state.accounts.isNotEmpty(),
                    onClick = {
                        onDismissMessage()
                        activeSheet = AccountsSheet.Reconcile
                    },
                    modifier = Modifier.weight(1f),
                )
                DiscreetActionPill(
                    label = sortOrder.label,
                    icon = PhosphorIcons.Regular.ArrowsDownUp,
                    enabled = state.accounts.size >= 2,
                    onClick = {
                        val next = (AccountsSortOrder.entries.indexOf(sortOrder) + 1) % AccountsSortOrder.entries.size
                        sortOrder = AccountsSortOrder.entries[next]
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // Feedback banner (message or error)
            val feedbackText = state.errorMessage ?: state.message
            if (feedbackText != null) {
                val isError = state.errorMessage != null
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isError) (semanticColors.expense.bg ?: colors.primarySoft) else colors.surface3,
                            BiyuyoTheme.shapes.pill,
                        )
                        .clickable(onClick = onDismissMessage)
                        .padding(horizontal = spacing.lg, vertical = spacing.sm),
                ) {
                    BasicText(
                        text = feedbackText.uppercase(),
                        style = typography.monoLabel.copy(
                            color = if (isError) semanticColors.expense.fg else colors.onSurface,
                        ),
                    )
                }
            }

            // Grouped clean container with subtle dividers and vertical per-row layout (zero truncation)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                BasicText(
                    text = "ACTIVAS · ${filteredAccounts.size} CUENTAS",
                    modifier = Modifier.padding(horizontal = spacing.xs),
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                )

                if (filteredAccounts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(style.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Card))
                            .padding(spacing.xl),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "Sin cuentas en esta moneda",
                            style = typography.body.copy(color = colors.onSurfaceVariant),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(BiyuyoTheme.shapes.card)
                            .then(style.surfaceModifier(BiyuyoTheme.shapes.card, SurfaceRole.Card)),
                    ) {
                        filteredAccounts.forEachIndexed { index, item ->
                            if (index > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = spacing.xl)
                                        .height(1.dp)
                                        .background(colors.surface3),
                                )
                            }
                            val isWallet = isWalletAccount(item.account, walletAccountIds)
                            AccountGroupedRow(
                                item = item,
                                bcvUsdRate = bcvUsdRate,
                                isFavorite = item.account.id == favoriteAccountId,
                                isWallet = isWallet,
                                onToggleFavorite = { onToggleFavorite(item.account.id) },
                                onClick = {
                                    onDismissMessage()
                                    editingAccount = item
                                    activeSheet = AccountsSheet.Edit
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(dockClearance + spacing.xl))
        }

        // Sheet: Create Account
        BiyuyoBottomSheet(
            visible = activeSheet == AccountsSheet.Create,
            onDismiss = { activeSheet = AccountsSheet.None },
        ) {
            CreateAccountSheetContent(
                profiles = state.profiles,
                defaultProfileId = state.activeProfileId ?: Profile.DEFAULT_PROFILE_ID,
                onConfirm = { name, visualKind, currency, opening, profileId, alertEnabled, minBalance ->
                    onCreateAccount(name, visualKind, currency, opening, profileId, alertEnabled, minBalance)
                    activeSheet = AccountsSheet.None
                },
            )
        }

        // Sheet: Transfer between accounts
        BiyuyoBottomSheet(
            visible = activeSheet == AccountsSheet.Transfer,
            onDismiss = { activeSheet = AccountsSheet.None },
        ) {
            TransferSheetContent(
                accounts = state.accounts,
                onConfirm = { fromId, toId, amount, destAmount ->
                    onTransfer(fromId, toId, amount, destAmount, null)
                    activeSheet = AccountsSheet.None
                },
            )
        }

        // Sheet: Quick Reconcile / Adjust
        BiyuyoBottomSheet(
            visible = activeSheet == AccountsSheet.Reconcile,
            onDismiss = { activeSheet = AccountsSheet.None },
        ) {
            ReconcileSheetContent(
                accounts = state.accounts,
                onConfirm = { accountId, realBalance ->
                    onReconcile(accountId, realBalance)
                    activeSheet = AccountsSheet.None
                },
            )
        }

        // Sheet: Edit or Archive Account
        BiyuyoBottomSheet(
            visible = activeSheet == AccountsSheet.Edit && editingAccount != null,
            onDismiss = {
                activeSheet = AccountsSheet.None
                editingAccount = null
            },
        ) {
            val target = editingAccount
            if (target != null) {
                EditAccountSheetContent(
                    item = target,
                    profiles = state.profiles,
                    initialIsWallet = isWalletAccount(target.account, walletAccountIds),
                    canArchive = state.accounts.size > 1,
                    onSave = { name, visualKind, profileId, alertEnabled, minBalance ->
                        onEditAccount(target.account.id, name, visualKind, profileId, alertEnabled, minBalance)
                        activeSheet = AccountsSheet.None
                        editingAccount = null
                    },
                    onArchive = {
                        onArchiveAccount(target.account.id)
                        activeSheet = AccountsSheet.None
                        editingAccount = null
                    },
                )
            }
        }
    }
}

@Composable
private fun DiscreetActionPill(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Row(
        modifier = modifier
            .clip(BiyuyoTheme.shapes.pill)
            .background(colors.surfaceVariant, BiyuyoTheme.shapes.pill)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = spacing.sm, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BiyuyoIcon(
            icon = icon,
            contentDescription = null,
            tint = if (enabled) colors.onSurface else colors.onSurface3,
            size = 14.dp,
        )
        BasicText(
            text = label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = typography.caption.copy(
                color = if (enabled) colors.onSurface else colors.onSurface3,
            ),
        )
    }
}

/**
 * Vertical-hierarchy row inside the grouped accounts container:
 * - Top line: brand monogram/icon badge + FULL account name + favorite star (☆ / ★).
 * - Bottom line: kind & currency metadata + FULL balance & USD equivalent (never truncated).
 */
@Composable
private fun AccountGroupedRow(
    item: AccountBalanceItem,
    bcvUsdRate: BigDecimal?,
    isFavorite: Boolean,
    isWallet: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography
    val formatted = MoneyDisplayFormatter.format(item.balance)
    val balanceSign = if (formatted.sign == MoneySign.NEGATIVE) "−" else ""

    val usdEquivalent = if (
        item.account.currency == CurrencyCode("VES") &&
        bcvUsdRate != null &&
        bcvUsdRate > BigDecimal.ZERO
    ) {
        val eq = item.balance.amount.divide(bcvUsdRate, eqDecimalMode)
        val eqFormatted = MoneyDisplayFormatter.format(Money(eq, CurrencyCode("USD")))
        val eqSign = if (eqFormatted.sign == MoneySign.NEGATIVE) "−" else ""
        "≈ $eqSign${eqFormatted.symbol} ${eqFormatted.amount} BCV"
    } else {
        null
    }

    val monogram = institutionMonogram(item.account.name)
    val kindLabel = if (isWallet) "WALLET / CRYPTO" else labelFor(item.account.accountType)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        // Line 1: Differentiated icon/monogram + FULL account name + favorite star
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(rowIconCircleSize)
                    .background(colors.surfaceVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (monogram != null) {
                    BasicText(
                        text = monogram,
                        style = typography.monoLabel.copy(color = colors.onSurface),
                        maxLines = 1,
                    )
                } else {
                    BiyuyoIcon(
                        icon = if (isWallet) PhosphorIcons.Regular.CurrencyBtc else iconFor(item.account.accountType),
                        contentDescription = null,
                        tint = colors.onSurface,
                        size = 18.dp,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    text = item.account.name,
                    style = typography.bodyStrong.copy(color = colors.onSurface),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "$kindLabel · ${item.account.currency.value}",
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    if (item.alertLevel == AlertLevel.CRITICAL || item.alertLevel == AlertLevel.WARNING) {
                        val isCritical = item.alertLevel == AlertLevel.CRITICAL
                        Row(
                            modifier = Modifier
                                .clip(BiyuyoTheme.shapes.pill)
                                .background(
                                    if (isCritical) colors.primary else colors.surfaceVariant,
                                    BiyuyoTheme.shapes.pill,
                                )
                                .padding(horizontal = spacing.sm, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!isCritical) {
                                Box(modifier = Modifier.size(5.dp).background(colors.primary, CircleShape))
                            }
                            BasicText(
                                text = if (isCritical) "SALDO BAJO" else "CERCA MÍN.",
                                style = typography.monoLabel.copy(
                                    color = if (isCritical) onColorFor(colors.primary) else colors.onSurface,
                                ),
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isFavorite) colors.primarySoft else colors.surfaceVariant, CircleShape)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center,
            ) {
                BiyuyoIcon(
                    icon = PhosphorIcons.Regular.Star,
                    contentDescription = if (isFavorite) "Cuenta favorita" else "Marcar como favorita",
                    tint = if (isFavorite) colors.primary else colors.onSurface3,
                    size = 18.dp,
                )
            }
        }

        // Line 2: Full native balance + USD equivalent side-by-side (zero collision with bank name)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = rowIconCircleSize + spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            BasicText(
                text = "$balanceSign${formatted.symbol} ${formatted.amount}",
                style = typography.display.copy(fontSize = rowBalanceFontSize, color = colors.onSurface),
                maxLines = 1,
                softWrap = false,
            )
            if (usdEquivalent != null) {
                BasicText(
                    text = usdEquivalent,
                    style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CreateAccountSheetContent(
    profiles: List<Profile>,
    defaultProfileId: String,
    onConfirm: (
        name: String,
        visualKind: VisualAccountKind,
        currency: String,
        openingBalance: String,
        profileId: String,
        alertEnabled: Boolean,
        minimumBalance: String,
    ) -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    var name by rememberSaveable { mutableStateOf("") }
    var currency by rememberSaveable { mutableStateOf("USD") }
    var visualKind by rememberSaveable { mutableStateOf(VisualAccountKind.CASH) }
    var opening by rememberSaveable { mutableStateOf("0") }
    var selectedProfileId by rememberSaveable(defaultProfileId) { mutableStateOf(defaultProfileId) }
    var alertEnabled by rememberSaveable { mutableStateOf(false) }
    var minimumBalance by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Nueva cuenta", style = typography.title.copy(color = colors.onSurface))

        NothingSheetInput(label = "NOMBRE", value = name, placeholder = "Ej. Banco de Venezuela", onValueChange = { name = it })

        if (profiles.size > 1) {
            BasicText(text = "PERFIL", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                profiles.forEach { profile ->
                    NothingSelectablePill(
                        label = profile.name,
                        selected = selectedProfileId == profile.id,
                        onClick = { selectedProfileId = profile.id },
                    )
                }
            }
        }

        BasicText(text = "MONEDA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf("USD", "VES", "USDT", "EUR").forEach { code ->
                NothingSelectablePill(
                    label = code,
                    selected = currency == code,
                    onClick = {
                        currency = code
                        if (code == "USDT") visualKind = VisualAccountKind.WALLET
                    },
                )
            }
        }

        BasicText(text = "TIPO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            VisualAccountKind.entries.forEach { kind ->
                NothingSelectablePill(
                    label = kind.label,
                    selected = visualKind == kind,
                    onClick = { visualKind = kind },
                )
            }
        }

        NothingSheetInput(
            label = "SALDO INICIAL",
            value = opening,
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal,
            onValueChange = { opening = it },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text = "ALERTA DE SALDO MÍNIMO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            NothingSelectablePill(
                label = if (alertEnabled) "Activa" else "Desactivada",
                selected = alertEnabled,
                onClick = { alertEnabled = !alertEnabled },
            )
        }
        if (alertEnabled) {
            NothingSheetInput(
                label = "SALDO MÍNIMO ($currency)",
                value = minimumBalance,
                placeholder = "Ej. 50.00",
                keyboardType = KeyboardType.Decimal,
                onValueChange = { minimumBalance = it },
            )
        }

        NothingPrimaryCta(
            label = "GUARDAR CUENTA",
            onClick = { onConfirm(name, visualKind, currency, opening, selectedProfileId, alertEnabled, minimumBalance) },
        )

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun TransferSheetContent(
    accounts: List<AccountBalanceItem>,
    onConfirm: (fromId: String, toId: String, amount: String, destAmount: String?) -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    var fromId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.account?.id.orEmpty()) }
    var toId by rememberSaveable { mutableStateOf(accounts.getOrNull(1)?.account?.id.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf("") }
    var destAmount by rememberSaveable { mutableStateOf("") }

    val fromAcc = accounts.firstOrNull { it.account.id == fromId }?.account
    val toAcc = accounts.firstOrNull { it.account.id == toId }?.account
    val crossCurrency = fromAcc != null && toAcc != null && fromAcc.currency != toAcc.currency

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Transferir / Cambio", style = typography.title.copy(color = colors.onSurface))

        BasicText(text = "DESDE", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            accounts.forEach { item ->
                NothingSelectablePill(
                    label = item.account.name,
                    selected = item.account.id == fromId,
                    onClick = { fromId = item.account.id },
                )
            }
        }

        BasicText(text = "HACIA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            accounts.forEach { item ->
                NothingSelectablePill(
                    label = item.account.name,
                    selected = item.account.id == toId,
                    onClick = { toId = item.account.id },
                )
            }
        }

        NothingSheetInput(
            label = "MONTO ORIGEN (${fromAcc?.currency?.value ?: ""})",
            value = amount,
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal,
            onValueChange = { amount = it },
        )

        if (crossCurrency) {
            NothingSheetInput(
                label = "MONTO RECIBIDO (${toAcc?.currency?.value ?: ""})",
                value = destAmount,
                placeholder = "0.00",
                keyboardType = KeyboardType.Decimal,
                onValueChange = { destAmount = it },
            )
        }

        NothingPrimaryCta(
            label = "CONFIRMAR TRANSFERENCIA",
            onClick = { onConfirm(fromId, toId, amount, destAmount.takeIf { crossCurrency }) },
        )

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun ReconcileSheetContent(
    accounts: List<AccountBalanceItem>,
    onConfirm: (accountId: String, realBalance: String) -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    var selectedId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.account?.id.orEmpty()) }
    var realBalance by rememberSaveable { mutableStateOf("") }
    val selected = accounts.firstOrNull { it.account.id == selectedId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Ajuste rápido", style = typography.title.copy(color = colors.onSurface))

        BasicText(text = "CUENTA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            accounts.forEach { item ->
                NothingSelectablePill(
                    label = item.account.name,
                    selected = item.account.id == selectedId,
                    onClick = { selectedId = item.account.id },
                )
            }
        }

        if (selected != null) {
            val currentFmt = MoneyDisplayFormatter.format(selected.balance)
            BasicText(
                text = "SALDO REGISTRADO: ${currentFmt.symbol} ${currentFmt.amount}",
                style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
            )
        }

        NothingSheetInput(
            label = "SALDO REAL ACTUAL",
            value = realBalance,
            placeholder = "0.00",
            keyboardType = KeyboardType.Decimal,
            onValueChange = { realBalance = it },
        )

        NothingPrimaryCta(
            label = "AJUSTAR SALDO",
            onClick = { onConfirm(selectedId, realBalance) },
        )

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun EditAccountSheetContent(
    item: AccountBalanceItem,
    profiles: List<Profile>,
    initialIsWallet: Boolean,
    canArchive: Boolean,
    onSave: (
        name: String,
        visualKind: VisualAccountKind,
        profileId: String,
        alertEnabled: Boolean,
        minimumBalance: String,
    ) -> Unit,
    onArchive: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val semanticColors = BiyuyoTheme.semanticColors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    var name by remember(item.account.id) { mutableStateOf(item.account.name) }
    var selectedProfileId by remember(item.account.id) { mutableStateOf(item.account.profileId) }
    var alertEnabled by remember(item.account.id) { mutableStateOf(item.account.alertEnabled) }
    var minimumBalance by remember(item.account.id) {
        mutableStateOf(item.account.minimumBalance?.amount?.toStringExpanded().orEmpty())
    }
    var visualKind by remember(item.account.id) {
        mutableStateOf(
            if (initialIsWallet) {
                VisualAccountKind.WALLET
            } else {
                when (item.account.accountType) {
                    AccountType.CASH -> VisualAccountKind.CASH
                    AccountType.SAVINGS -> VisualAccountKind.SAVINGS
                    else -> VisualAccountKind.BANK
                }
            },
        )
    }
    var confirmingArchive by remember(item.account.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Editar cuenta", style = typography.title.copy(color = colors.onSurface))

        NothingSheetInput(
            label = "NOMBRE",
            value = name,
            placeholder = "Nombre de la cuenta",
            onValueChange = { name = it },
        )

        BasicText(
            text = "MONEDA · ${item.account.currency.value} (NO MODIFICABLE)",
            style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
        )

        BasicText(text = "TIPO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            VisualAccountKind.entries.forEach { kind ->
                NothingSelectablePill(
                    label = kind.label,
                    selected = visualKind == kind,
                    onClick = { visualKind = kind },
                )
            }
        }

        if (profiles.size > 1) {
            BasicText(text = "PERFIL", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                profiles.forEach { profile ->
                    NothingSelectablePill(
                        label = profile.name,
                        selected = selectedProfileId == profile.id,
                        onClick = { selectedProfileId = profile.id },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text = "ALERTA DE SALDO MÍNIMO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            NothingSelectablePill(
                label = if (alertEnabled) "Activa" else "Desactivada",
                selected = alertEnabled,
                onClick = { alertEnabled = !alertEnabled },
            )
        }
        if (alertEnabled) {
            NothingSheetInput(
                label = "SALDO MÍNIMO (${item.account.currency.value})",
                value = minimumBalance,
                placeholder = "Ej. 50.00",
                keyboardType = KeyboardType.Decimal,
                onValueChange = { minimumBalance = it },
            )
        }

        NothingPrimaryCta(
            label = "GUARDAR CAMBIOS",
            onClick = { onSave(name, visualKind, selectedProfileId, alertEnabled, minimumBalance) },
        )

        if (canArchive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(BiyuyoTheme.shapes.pill)
                    .background(
                        if (confirmingArchive) (semanticColors.expense.bg ?: colors.primarySoft) else colors.surfaceVariant,
                        BiyuyoTheme.shapes.pill,
                    )
                    .clickable {
                        if (confirmingArchive) onArchive() else confirmingArchive = true
                    }
                    .padding(vertical = spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = if (confirmingArchive) "CONFIRMAR ARCHIVADO" else "ARCHIVAR CUENTA",
                    style = typography.monoLabel.copy(
                        color = if (confirmingArchive) semanticColors.expense.fg else colors.onSurfaceVariant,
                    ),
                )
            }
        } else {
            BasicText(
                text = "DEBE QUEDAR AL MENOS UNA CUENTA ACTIVA",
                style = typography.monoLabel.copy(color = colors.onSurface3),
            )
        }

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun NothingSelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Row(
        modifier = Modifier
            .clip(BiyuyoTheme.shapes.pill)
            .background(if (selected) colors.surface3 else colors.surfaceVariant, BiyuyoTheme.shapes.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Box(modifier = Modifier.size(6.dp).background(colors.primary, CircleShape))
        }
        BasicText(
            text = label,
            style = typography.caption.copy(color = if (selected) colors.onSurface else colors.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NothingSheetInput(
    label: String,
    value: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit,
) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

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
                .background(colors.surfaceVariant, BiyuyoTheme.shapes.formCard)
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
private fun NothingPrimaryCta(label: String, onClick: () -> Unit) {
    val colors = BiyuyoTheme.colors
    val spacing = BiyuyoTheme.spacing
    val typography = BiyuyoTheme.typography

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BiyuyoTheme.shapes.pill)
            .background(colors.primary, BiyuyoTheme.shapes.pill)
            .clickable(onClick = onClick)
            .padding(vertical = spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = typography.monoLabel.copy(color = onColorFor(colors.primary)),
        )
    }
}

private fun isWalletAccount(account: Account, walletAccountIds: Set<String>): Boolean {
    if (account.id in walletAccountIds) return true
    if (account.currency.value == "USDT") return true
    val lower = account.name.lowercase()
    return listOf("binance", "wallet", "crypto", "cripto", "usdt", "zinli", "wally", "paypal", "airtm", "eldorado")
        .any { it in lower }
}

private fun institutionMonogram(name: String): String? {
    val lower = name.lowercase()
    return when {
        "venezuela" in lower || "bdv" in lower -> "BDV"
        "venezolano" in lower || "bvc" in lower -> "BVC"
        "banesco" in lower -> "BAN"
        "mercantil" in lower -> "MER"
        "provincial" in lower || "bbva" in lower -> "BBV"
        "tesoro" in lower -> "TES"
        "bnc" in lower || "nacional de cr" in lower -> "BNC"
        "exterior" in lower -> "EXT"
        "bancamiga" in lower -> "BAM"
        "binance" in lower -> "BIN"
        "zelle" in lower -> "ZEL"
        "zinli" in lower -> "ZIN"
        "wally" in lower -> "WAL"
        "paypal" in lower -> "PPL"
        else -> null
    }
}

private fun convertAccountAmount(
    amount: BigDecimal,
    from: String,
    to: String,
    bcvUsdRate: BigDecimal?,
    bcvEurRate: BigDecimal?,
    usdtRate: BigDecimal?,
): BigDecimal {
    if (from == to) return amount
    val fromVes = accountVesRateFor(from, bcvUsdRate, bcvEurRate, usdtRate) ?: return BigDecimal.ZERO
    val toVes = accountVesRateFor(to, bcvUsdRate, bcvEurRate, usdtRate) ?: return BigDecimal.ZERO
    if (toVes <= BigDecimal.ZERO) return BigDecimal.ZERO
    return (amount * fromVes).divide(toVes, eqDecimalMode)
}

private fun accountVesRateFor(
    currency: String,
    bcvUsdRate: BigDecimal?,
    bcvEurRate: BigDecimal?,
    usdtRate: BigDecimal?,
): BigDecimal? = when (currency) {
    "VES" -> BigDecimal.ONE
    "USD" -> bcvUsdRate?.takeIf { it > BigDecimal.ZERO }
    "EUR" -> bcvEurRate?.takeIf { it > BigDecimal.ZERO }
    "USDT" -> (usdtRate ?: bcvUsdRate)?.takeIf { it > BigDecimal.ZERO }
    else -> null
}

private fun iconFor(type: AccountType): ImageVector = when (type) {
    AccountType.CASH -> PhosphorIcons.Regular.Money
    AccountType.BANK -> PhosphorIcons.Regular.Bank
    AccountType.SAVINGS -> PhosphorIcons.Regular.PiggyBank
    AccountType.CREDIT_CARD_RESERVED -> PhosphorIcons.Regular.CreditCard
}

private fun labelFor(type: AccountType): String = when (type) {
    AccountType.CASH -> "EFECTIVO"
    AccountType.BANK -> "BANCO"
    AccountType.SAVINGS -> "AHORRO"
    AccountType.CREDIT_CARD_RESERVED -> "CRÉDITO"
}
