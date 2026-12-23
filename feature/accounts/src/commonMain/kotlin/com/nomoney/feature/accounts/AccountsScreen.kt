package com.nomoney.feature.accounts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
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
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.LocalSurfaceStyle
import com.nomoney.designsystem.color.entitySwatchFor
import com.nomoney.designsystem.color.entitySwatches
import com.nomoney.designsystem.color.tint
import com.nomoney.designsystem.dimension.dockClearance
import com.nomoney.designsystem.surface.SurfaceRole
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.ledger.domain.AlertLevel
import com.nomoney.ledger.domain.Profile
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.money.MoneySign
import com.nomoney.ui.button.HeaderCreatePill
import com.nomoney.ui.color.onColorFor
import com.nomoney.ui.divider.NothingDottedHorizontalDivider
import com.nomoney.ui.divider.NothingDottedVerticalDivider
import com.nomoney.ui.feedback.LocalNoMoneyFeedback
import com.nomoney.ui.icon.NoMoneyIcon
import com.nomoney.ui.modal.NoMoneyBottomSheet
import com.nomoney.ui.modal.NothingFullScreenForm
import com.nomoney.ui.modal.PlatformBackHandler
import kotlin.math.roundToInt
import org.koin.compose.viewmodel.koinViewModel

@Immutable
data class AccountVisualStyle(
    val colorKey: String? = null,
    val monogram: String? = null,
)

private data class AccountDistributionSegment(
    val label: String,
    val colorKey: String?,
    val fraction: Float,
    val percent: Int,
)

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
    CARD("Tarjeta", AccountType.CARD),
    WALLET("Wallet / Crypto", AccountType.BANK),
    SAVINGS("Ahorro", AccountType.SAVINGS),
}

@Composable
fun AccountsRoute(
    bcvUsdRate: BigDecimal? = null,
    bcvEurRate: BigDecimal? = null,
    usdtRate: BigDecimal? = null,
    verifiedBcvUsdRate: BigDecimal? = null,
    verifiedBcvEurRate: BigDecimal? = null,
    verifiedUsdtRate: BigDecimal? = null,
    favoriteAccountId: String? = null,
    onToggleFavorite: (String) -> Unit = {},
    walletAccountIds: Set<String> = emptySet(),
    onSetAccountWalletFlag: (accountId: String, isWallet: Boolean) -> Unit = { _, _ -> },
    accountVisuals: Map<String, AccountVisualStyle> = emptyMap(),
    onSetAccountVisual: (accountId: String, colorKey: String?, monogram: String?) -> Unit = { _, _, _ -> },
    initialCurrencyFilter: String? = null,
    onCurrencyFilterConsumed: () -> Unit = {},
    onMutated: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: AccountsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val feedback = LocalNoMoneyFeedback.current
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { feedback.error(it) }
    }
    AccountsScreen(
        state = state,
        bcvUsdRate = bcvUsdRate,
        bcvEurRate = bcvEurRate,
        usdtRate = usdtRate,
        verifiedBcvUsdRate = verifiedBcvUsdRate,
        verifiedBcvEurRate = verifiedBcvEurRate,
        verifiedUsdtRate = verifiedUsdtRate,
        favoriteAccountId = favoriteAccountId,
        walletAccountIds = walletAccountIds,
        accountVisuals = accountVisuals,
        initialCurrencyFilter = initialCurrencyFilter,
        onCurrencyFilterConsumed = onCurrencyFilterConsumed,
        onToggleFavorite = onToggleFavorite,
        onCreateAccount = { name, visualKind, currency, opening, profileId, alertEnabled, minBalance, colorKey, monogram ->
            viewModel.createAccount(
                name = name,
                type = visualKind.domainType,
                currencyCode = currency,
                openingBalanceRaw = opening,
                profileId = profileId,
                alertEnabled = alertEnabled,
                minimumBalanceRaw = minBalance,
                onSuccess = { createdId ->
                    onSetAccountWalletFlag(createdId, visualKind == VisualAccountKind.WALLET)
                    onSetAccountVisual(createdId, colorKey, monogram)
                    feedback.success("Cuenta creada")
                    onMutated()
                },
            )
        },
        onEditAccount = { accountId, name, visualKind, currency, profileId, alertEnabled, minBalance, colorKey, monogram ->
            onSetAccountWalletFlag(accountId, visualKind == VisualAccountKind.WALLET)
            onSetAccountVisual(accountId, colorKey, monogram)
            viewModel.editAccount(
                accountId = accountId,
                name = name,
                type = visualKind.domainType,
                currencyCode = currency,
                profileId = profileId,
                alertEnabled = alertEnabled,
                minimumBalanceRaw = minBalance,
                onSuccess = {
                    feedback.success("Cuenta actualizada")
                    onMutated()
                },
            )
        },
        onArchiveAccount = { accountId ->
            viewModel.archiveAccount(
                accountId,
                onSuccess = {
                    feedback.delete("Cuenta archivada")
                    onMutated()
                },
            )
        },
        onTransfer = { fromId, toId, amount, destAmount, note ->
            viewModel.transfer(
                fromId,
                toId,
                amount,
                destAmount,
                note,
                onSuccess = {
                    feedback.success("Transferencia registrada")
                    onMutated()
                },
            )
        },
        onReconcile = { accountId, realBalance ->
            viewModel.reconcile(
                accountId,
                realBalance,
                onSuccess = {
                    feedback.success("Saldo ajustado")
                    onMutated()
                },
            )
        },
        onSetDisplayCurrency = { accountId, currencyCode ->
            viewModel.setDisplayCurrency(
                accountId = accountId,
                currencyCode = currencyCode,
                onSuccess = onMutated,
            )
        },
        onConvertAccount = { sourceId, newName, targetCurrency, rateRaw, destRaw, onDone ->
            viewModel.convertAccountCurrency(
                sourceAccountId = sourceId,
                newAccountName = newName,
                targetCurrencyCode = targetCurrency,
                confirmedRateRaw = rateRaw,
                destinationAmountRaw = destRaw,
                onSuccess = {
                    feedback.success("Cuenta convertida")
                    onMutated()
                    onDone()
                },
            )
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
    verifiedBcvUsdRate: BigDecimal? = null,
    verifiedBcvEurRate: BigDecimal? = null,
    verifiedUsdtRate: BigDecimal? = null,
    favoriteAccountId: String? = null,
    walletAccountIds: Set<String> = emptySet(),
    accountVisuals: Map<String, AccountVisualStyle> = emptyMap(),
    initialCurrencyFilter: String? = null,
    onCurrencyFilterConsumed: () -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onCreateAccount: (
        name: String,
        visualKind: VisualAccountKind,
        currency: String,
        openingBalance: String,
        profileId: String?,
        alertEnabled: Boolean,
        minimumBalance: String,
        colorKey: String?,
        monogram: String?,
    ) -> Unit,
    onEditAccount: (
        accountId: String,
        name: String,
        visualKind: VisualAccountKind,
        currency: String,
        profileId: String?,
        alertEnabled: Boolean,
        minimumBalance: String,
        colorKey: String?,
        monogram: String?,
    ) -> Unit,
    onArchiveAccount: (accountId: String) -> Unit,
    onTransfer: (fromId: String, toId: String, amount: String, destAmount: String?, note: String?) -> Unit,
    onReconcile: (accountId: String, realBalance: String) -> Unit,
    onSetDisplayCurrency: (accountId: String, currencyCode: String?) -> Unit = { _, _ -> },
    onConvertAccount: (
        sourceAccountId: String,
        newAccountName: String,
        targetCurrencyCode: String,
        confirmedRateRaw: String,
        destinationAmountRaw: String,
        onDone: () -> Unit,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val style = LocalSurfaceStyle.current
    val motion = NoMoneyTheme.motion

    var activeSheet by remember { mutableStateOf(AccountsSheet.None) }
    var editingAccount by remember { mutableStateOf<AccountBalanceItem?>(null) }
    var selectedAccountId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedAccount = state.accounts.firstOrNull { it.account.id == selectedAccountId }
    LaunchedEffect(state.accounts, state.isLoading, selectedAccountId) {
        if (!state.isLoading && selectedAccountId != null && selectedAccount == null) {
            selectedAccountId = null
        }
    }
    PlatformBackHandler(enabled = selectedAccountId != null && activeSheet == AccountsSheet.None) {
        selectedAccountId = null
    }
    var currencyFilter by rememberSaveable { mutableStateOf(AccountsCurrencyFilter.ALL) }
    var sortOrder by rememberSaveable { mutableStateOf(AccountsSortOrder.FAVORITE) }
    var displayCurrencyCode by rememberSaveable { mutableStateOf("USD") }

    LaunchedEffect(initialCurrencyFilter) {
        if (initialCurrencyFilter != null) {
            currencyFilter = AccountsCurrencyFilter.entries.firstOrNull {
                it.code.equals(initialCurrencyFilter, ignoreCase = true)
            } ?: AccountsCurrencyFilter.ALL
            onCurrencyFilterConsumed()
        }
    }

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

    val distributionSegments = remember(state.accounts, accountVisuals, bcvUsdRate, bcvEurRate, usdtRate) {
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
            val top = usdValues.take(4).map { (item, value) ->
                val rawFrac = value.divide(total, eqDecimalMode).floatValue(exactRequired = false)
                val visual = accountVisuals[item.account.id]
                val shortLabel = visual?.monogram?.takeIf { it.isNotBlank() }
                    ?: institutionMonogram(item.account.name)
                    ?: item.account.name.trim().take(6).uppercase()
                AccountDistributionSegment(
                    label = shortLabel,
                    colorKey = visual?.colorKey,
                    fraction = rawFrac.coerceIn(0.05f, 1f),
                    percent = (rawFrac * 100f).roundToInt().coerceAtLeast(1),
                )
            }
            val restValue = usdValues.drop(4).fold(BigDecimal.ZERO) { acc, pair -> acc + pair.second }
            if (restValue > BigDecimal.ZERO) {
                val restFrac = restValue.divide(total, eqDecimalMode).floatValue(exactRequired = false)
                top + AccountDistributionSegment(
                    label = "OTRAS",
                    colorKey = null,
                    fraction = restFrac.coerceIn(0.05f, 1f),
                    percent = (restFrac * 100f).roundToInt().coerceAtLeast(1),
                )
            } else {
                top
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedAccount,
            contentKey = { it?.account?.id },
            transitionSpec = {
                fadeIn(tween(motion.standard, easing = motion.enter)) togetherWith
                    fadeOut(tween(motion.standard, easing = motion.exit))
            },
            label = "account detail",
        ) { displayedAccount ->
        if (displayedAccount != null) {
            AccountDetailScreen(
                item = displayedAccount,
                isWallet = isWalletAccount(displayedAccount.account, walletAccountIds),
                verifiedBcvUsdRate = verifiedBcvUsdRate,
                verifiedBcvEurRate = verifiedBcvEurRate,
                verifiedUsdtRate = verifiedUsdtRate,
                onSelectDisplayCurrency = { code ->
                    onSetDisplayCurrency(displayedAccount.account.id, code)
                },
                onConvertAccount = { newName, targetCode, rateRaw, destRaw, onDone ->
                    onConvertAccount(displayedAccount.account.id, newName, targetCode, rateRaw, destRaw, onDone)
                },
                onTransfer = {
                    onDismissMessage()
                    activeSheet = AccountsSheet.Transfer
                },
                onReconcile = {
                    onDismissMessage()
                    activeSheet = AccountsSheet.Reconcile
                },
                onBack = { selectedAccountId = null },
                onEdit = {
                    onDismissMessage()
                    editingAccount = displayedAccount
                    activeSheet = AccountsSheet.Edit
                },
            )
        } else Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.xl, vertical = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.xl),
        ) {
            // Header: Red dot + Ndot57 "CUENTAS" + Signal Red circular `+` hardware disc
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
                        text = "CUENTAS",
                        style = typography.display.copy(fontSize = 18.sp, color = colors.onSurface),
                    )
                }
                HeaderCreatePill(
                    label = "Crear",
                    onClick = {
                        onDismissMessage()
                        activeSheet = AccountsSheet.Create
                    },
                )
            }

            // Borderless Nothing OS Hero + Unified Triple Equivalents Instrument Strip + Segmented Distribution Bar
            val heroAccounts = remember(filteredAccounts, state.accounts, currencyFilter) {
                if (currencyFilter == AccountsCurrencyFilter.ALL) state.accounts else filteredAccounts
            }
            val heroCurrencyCode = remember(currencyFilter, displayCurrencyCode) {
                when (currencyFilter) {
                    AccountsCurrencyFilter.ALL -> displayCurrencyCode
                    AccountsCurrencyFilter.USD -> "USD"
                    AccountsCurrencyFilter.VES -> "VES"
                    AccountsCurrencyFilter.USDT -> "USDT"
                }
            }
            val heroTotalMoney = remember(heroAccounts, heroCurrencyCode, bcvUsdRate, bcvEurRate, usdtRate) {
                val sum = heroAccounts.fold(BigDecimal.ZERO) { acc, item ->
                    acc + convertAccountAmount(
                        amount = item.balance.amount,
                        from = item.account.currency.value,
                        to = heroCurrencyCode,
                        bcvUsdRate = bcvUsdRate,
                        bcvEurRate = bcvEurRate,
                        usdtRate = usdtRate,
                    )
                }
                Money(sum, CurrencyCode(heroCurrencyCode))
            }
            val eqUsdTotal = remember(heroAccounts, bcvUsdRate, bcvEurRate, usdtRate) {
                Money(
                    heroAccounts.fold(BigDecimal.ZERO) { acc, item ->
                        acc + convertAccountAmount(item.balance.amount, item.account.currency.value, "USD", bcvUsdRate, bcvEurRate, usdtRate)
                    },
                    CurrencyCode("USD"),
                )
            }
            val eqEurTotal = remember(heroAccounts, bcvUsdRate, bcvEurRate, usdtRate) {
                Money(
                    heroAccounts.fold(BigDecimal.ZERO) { acc, item ->
                        acc + convertAccountAmount(item.balance.amount, item.account.currency.value, "EUR", bcvUsdRate, bcvEurRate, usdtRate)
                    },
                    CurrencyCode("EUR"),
                )
            }
            val eqUsdtTotal = remember(heroAccounts, bcvUsdRate, bcvEurRate, usdtRate) {
                Money(
                    heroAccounts.fold(BigDecimal.ZERO) { acc, item ->
                        acc + convertAccountAmount(item.balance.amount, item.account.currency.value, "USDT", bcvUsdRate, bcvEurRate, usdtRate)
                    },
                    CurrencyCode("USDT"),
                )
            }
            val shareByAccountId = remember(heroAccounts, bcvUsdRate, bcvEurRate, usdtRate) {
                val usdPairs = heroAccounts.map { item ->
                    val v = convertAccountAmount(item.balance.amount, item.account.currency.value, "USD", bcvUsdRate, bcvEurRate, usdtRate)
                    item.account.id to if (v > BigDecimal.ZERO) v else BigDecimal.ZERO
                }
                val sumUsd = usdPairs.fold(BigDecimal.ZERO) { acc, (_, v) -> acc + v }
                if (sumUsd <= BigDecimal.ZERO) emptyMap()
                else usdPairs.associate { (id, v) ->
                    val pct = (v.divide(sumUsd, eqDecimalMode).toStringExpanded().toFloatOrNull() ?: 0f) * 100f
                    id to pct.roundToInt().coerceIn(0, 100)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = if (currencyFilter == AccountsCurrencyFilter.ALL) "BALANCE TOTAL" else "TOTAL · ${currencyFilter.label.uppercase()}",
                        style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
                    )
                    if (currencyFilter == AccountsCurrencyFilter.ALL) {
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
                                        Box(modifier = Modifier.size(4.dp).background(colors.primary, CircleShape))
                                    } else {
                                        Spacer(modifier = Modifier.size(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                val totalFmt = MoneyDisplayFormatter.format(heroTotalMoney)
                val totalSign = if (totalFmt.sign == MoneySign.NEGATIVE) "−" else ""
                BasicText(
                    text = "$totalSign${totalFmt.symbol} ${totalFmt.amount}",
                    style = typography.display.copy(fontSize = heroTotalFontSize, color = colors.onSurface),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Flat monoLabel equivalents readout directly on the dot-matrix canvas (zero card box, zero extra buttons)
                val equivalentsLine = remember(currencyFilter, displayCurrencyCode, eqUsdTotal, eqEurTotal, eqUsdtTotal) {
                    val pairs = listOf("USD" to eqUsdTotal, "EUR" to eqEurTotal, "USDT" to eqUsdtTotal)
                        .filter { (code, _) -> code != heroCurrencyCode }
                    pairs.joinToString("  ·  ") { (_, money) ->
                        val fmt = MoneyDisplayFormatter.format(money)
                        val sign = if (fmt.sign == MoneySign.NEGATIVE) "−" else ""
                        "≈ $sign${fmt.symbol} ${fmt.amount}"
                    }
                }
                if (equivalentsLine.isNotEmpty()) {
                    BasicText(
                        text = equivalentsLine,
                        style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Segmented Nothing OS distribution bar + wrapping FlowRow legend
                if (distributionSegments.isNotEmpty()) {
                    val fallbackPalette = listOf(
                        colors.primary,
                        colors.onSurface,
                        colors.onSurfaceVariant,
                        colors.surface3,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        BasicText(
                            text = "DISTRIBUCIÓN POR CUENTA",
                            style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurfaceVariant),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(distributionBarHeight),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            distributionSegments.forEachIndexed { idx, segment ->
                                val segColor = segment.colorKey?.let(::entitySwatchFor)?.swatch
                                    ?: fallbackPalette[idx % fallbackPalette.size]
                                Box(
                                    modifier = Modifier
                                        .weight(segment.fraction)
                                        .height(distributionBarHeight)
                                        .background(segColor, NoMoneyTheme.shapes.pill),
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            distributionSegments.forEachIndexed { idx, segment ->
                                val segColor = segment.colorKey?.let(::entitySwatchFor)?.swatch
                                    ?: fallbackPalette[idx % fallbackPalette.size]
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(modifier = Modifier.size(6.dp).background(segColor, CircleShape))
                                    BasicText(
                                        text = "${segment.label.uppercase()} ${segment.percent}%",
                                        style = typography.monoLabel.copy(
                                            fontSize = 9.5.sp,
                                            color = colors.onSurfaceVariant,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Borderless Nothing OS currency filter tabs with 4dp Signal Red active dot (wrapping FlowRow)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.lg),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                AccountsCurrencyFilter.entries.forEach { filter ->
                    val selected = currencyFilter == filter
                    Column(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { currencyFilter = filter },
                            )
                            .padding(vertical = spacing.xs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        BasicText(
                            text = filter.label.uppercase(),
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
                            NoMoneyTheme.shapes.pill,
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
                            .then(style.surfaceModifier(NoMoneyTheme.shapes.card, SurfaceRole.Card))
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
                            .clip(NoMoneyTheme.shapes.card)
                            .background(colors.surface.copy(alpha = 0.40f), NoMoneyTheme.shapes.card),
                    ) {
                        filteredAccounts.forEachIndexed { index, item ->
                            if (index > 0) {
                                NothingDottedHorizontalDivider(
                                    modifier = Modifier.padding(horizontal = spacing.xl),
                                )
                            }
                            val isWallet = isWalletAccount(item.account, walletAccountIds)
                            AccountGroupedRow(
                                item = item,
                                bcvUsdRate = bcvUsdRate,
                                sharePercent = shareByAccountId[item.account.id],
                                isFavorite = item.account.id == favoriteAccountId,
                                isWallet = isWallet,
                                visualStyle = accountVisuals[item.account.id],
                                onToggleFavorite = { onToggleFavorite(item.account.id) },
                                onClick = {
                                    onDismissMessage()
                                    selectedAccountId = item.account.id
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(dockClearance + spacing.xl))
        }
        }

        // Full-Screen Nothing OS Form: Create Account
        NothingFullScreenForm(
            visible = activeSheet == AccountsSheet.Create,
            title = "NUEVA CUENTA",
            onDismiss = { activeSheet = AccountsSheet.None },
        ) {
            CreateAccountSheetContent(
                profiles = state.profiles,
                defaultProfileId = state.activeProfileId ?: Profile.DEFAULT_PROFILE_ID,
                onConfirm = { name, visualKind, currency, opening, profileId, alertEnabled, minBalance, colorKey, monogram ->
                    onCreateAccount(name, visualKind, currency, opening, profileId, alertEnabled, minBalance, colorKey, monogram)
                    activeSheet = AccountsSheet.None
                },
            )
        }

        // Sheet: Transfer between accounts
        NoMoneyBottomSheet(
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
        NoMoneyBottomSheet(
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

        // Full-Screen Nothing OS Form: Edit or Archive Account
        NothingFullScreenForm(
            visible = activeSheet == AccountsSheet.Edit && editingAccount != null,
            title = "EDITAR CUENTA",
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
                    initialVisualStyle = accountVisuals[target.account.id],
                    canArchive = state.accounts.size > 1,
                    onSave = { name, visualKind, currency, profileId, alertEnabled, minBalance, colorKey, monogram ->
                        onEditAccount(target.account.id, name, visualKind, currency, profileId, alertEnabled, minBalance, colorKey, monogram)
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
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Row(
        modifier = modifier
            .clip(NoMoneyTheme.shapes.pill)
            .background(colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = spacing.sm, vertical = spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NoMoneyIcon(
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
    sharePercent: Int? = null,
    isFavorite: Boolean,
    isWallet: Boolean,
    visualStyle: AccountVisualStyle?,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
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

    val monogram = visualStyle?.monogram?.takeIf { it.isNotBlank() } ?: institutionMonogram(item.account.name)
    val customSwatch = visualStyle?.colorKey?.let(::entitySwatchFor)
    val badgeFg = customSwatch?.swatch ?: colors.onSurface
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
                modifier = Modifier.size(rowIconCircleSize),
                contentAlignment = Alignment.Center,
            ) {
                if (monogram != null) {
                    BasicText(
                        text = monogram,
                        style = typography.display.copy(fontSize = 14.sp, color = badgeFg),
                        maxLines = 1,
                    )
                } else {
                    NoMoneyIcon(
                        icon = if (isWallet) PhosphorIcons.Regular.CurrencyBtc else iconFor(item.account.accountType),
                        contentDescription = null,
                        tint = badgeFg,
                        size = 22.dp,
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
                        text = buildString {
                            append("$kindLabel · ${item.account.currency.value}")
                            if (sharePercent != null && sharePercent > 0) append(" · $sharePercent%")
                        },
                        style = typography.monoLabel.copy(color = colors.onSurfaceVariant),
                    )
                    if (item.alertLevel == AlertLevel.CRITICAL || item.alertLevel == AlertLevel.WARNING) {
                        val isCritical = item.alertLevel == AlertLevel.CRITICAL
                        Row(
                            modifier = Modifier
                                .clip(NoMoneyTheme.shapes.pill)
                                .background(
                                    if (isCritical) colors.primary else colors.surfaceVariant,
                                    NoMoneyTheme.shapes.pill,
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
                NoMoneyIcon(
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

        // Line 3: Monthly Income & Expense breakdown for this bank/account
        val incFmt = MoneyDisplayFormatter.format(item.monthlyIncome)
        val expFmt = MoneyDisplayFormatter.format(item.monthlyExpense)
        val semanticColors = NoMoneyTheme.semanticColors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = rowIconCircleSize + spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = "↑ +${incFmt.symbol} ${incFmt.amount}",
                style = typography.monoLabel.copy(
                    fontSize = 10.sp,
                    color = if (item.monthlyIncome.amount > BigDecimal.ZERO) semanticColors.income.fg else colors.onSurface3,
                ),
                maxLines = 1,
            )
            BasicText(
                text = "↓ -${expFmt.symbol} ${expFmt.amount}",
                style = typography.monoLabel.copy(
                    fontSize = 10.sp,
                    color = if (item.monthlyExpense.amount > BigDecimal.ZERO) colors.primary else colors.onSurface3,
                ),
                maxLines = 1,
            )
            BasicText(
                text = "MES",
                style = typography.monoLabel.copy(fontSize = 9.sp, color = colors.onSurface3),
                maxLines = 1,
            )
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
        colorKey: String?,
        monogram: String?,
    ) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var name by rememberSaveable { mutableStateOf("") }
    var monogram by rememberSaveable { mutableStateOf("") }
    var colorKey by rememberSaveable { mutableStateOf<String?>(null) }
    var currency by rememberSaveable { mutableStateOf("USD") }
    var visualKind by rememberSaveable { mutableStateOf(VisualAccountKind.CASH) }
    var opening by rememberSaveable { mutableStateOf("0") }
    var selectedProfileId by rememberSaveable(defaultProfileId) { mutableStateOf(defaultProfileId) }
    var alertEnabled by rememberSaveable { mutableStateOf(false) }
    var minimumBalance by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        NothingSheetInput(label = "NOMBRE", value = name, placeholder = "Ej. Banco de Venezuela", onValueChange = { name = it })

        NothingSheetInput(
            label = "SIGLAS (OPCIONAL, MÁX. 4)",
            value = monogram,
            placeholder = institutionMonogram(name) ?: "Ej. BDV, BIN, ₮",
            onValueChange = { monogram = it.uppercase().take(4) },
        )

        AccountColorPickerRow(
            selectedColorKey = colorKey,
            onSelect = { colorKey = it },
        )

        if (profiles.size > 1) {
            BasicText(text = "PERFIL", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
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
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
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
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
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
            onClick = {
                onConfirm(
                    name,
                    visualKind,
                    currency,
                    opening,
                    selectedProfileId,
                    alertEnabled,
                    minimumBalance,
                    colorKey,
                    monogram.trim().takeIf { it.isNotEmpty() },
                )
            },
        )

        Spacer(modifier = Modifier.height(dockClearance))
    }
}

@Composable
private fun TransferSheetContent(
    accounts: List<AccountBalanceItem>,
    onConfirm: (fromId: String, toId: String, amount: String, destAmount: String?) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Transferir / Cambio", style = typography.title.copy(color = colors.onSurface))

        BasicText(text = "DESDE", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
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
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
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
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var selectedId by rememberSaveable { mutableStateOf(accounts.firstOrNull()?.account?.id.orEmpty()) }
    var realBalance by rememberSaveable { mutableStateOf("") }
    val selected = accounts.firstOrNull { it.account.id == selectedId }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.xl, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        BasicText(text = "Ajuste rápido", style = typography.title.copy(color = colors.onSurface))

        BasicText(text = "CUENTA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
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
    initialVisualStyle: AccountVisualStyle?,
    canArchive: Boolean,
    onSave: (
        name: String,
        visualKind: VisualAccountKind,
        currency: String,
        profileId: String,
        alertEnabled: Boolean,
        minimumBalance: String,
        colorKey: String?,
        monogram: String?,
    ) -> Unit,
    onArchive: () -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val semanticColors = NoMoneyTheme.semanticColors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    var name by remember(item.account.id) { mutableStateOf(item.account.name) }
    var currency by remember(item.account.id) { mutableStateOf(item.account.currency.value) }
    var monogram by remember(item.account.id) { mutableStateOf(initialVisualStyle?.monogram.orEmpty()) }
    var colorKey by remember(item.account.id) { mutableStateOf(initialVisualStyle?.colorKey) }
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
                    AccountType.CARD -> VisualAccountKind.CARD
                    AccountType.SAVINGS -> VisualAccountKind.SAVINGS
                    else -> VisualAccountKind.BANK
                }
            },
        )
    }
    var confirmingArchive by remember(item.account.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.lg),
    ) {
        NothingSheetInput(
            label = "NOMBRE",
            value = name,
            placeholder = "Nombre de la cuenta",
            onValueChange = { name = it },
        )

        NothingSheetInput(
            label = "SIGLAS (OPCIONAL, MÁX. 4)",
            value = monogram,
            placeholder = institutionMonogram(name) ?: "Ej. BDV, BIN, ₮",
            onValueChange = { monogram = it.uppercase().take(4) },
        )

        AccountColorPickerRow(
            selectedColorKey = colorKey,
            onSelect = { colorKey = it },
        )

        BasicText(text = "MONEDA", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            listOf("USD", "VES", "USDT", "EUR").forEach { code ->
                NothingSelectablePill(
                    label = code,
                    selected = currency == code,
                    onClick = { currency = code },
                )
            }
        }
        if (currency != item.account.currency.value) {
            BasicText(
                text = "Se actualizará la moneda de la cuenta y su saldo inicial a $currency.",
                style = typography.caption.copy(color = colors.primary),
            )
        }

        BasicText(text = "TIPO", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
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
                label = "SALDO MÍNIMO ($currency)",
                value = minimumBalance,
                placeholder = "Ej. 50.00",
                keyboardType = KeyboardType.Decimal,
                onValueChange = { minimumBalance = it },
            )
        }

        NothingPrimaryCta(
            label = "GUARDAR CAMBIOS",
            onClick = {
                onSave(
                    name,
                    visualKind,
                    currency,
                    selectedProfileId,
                    alertEnabled,
                    minimumBalance,
                    colorKey,
                    monogram.trim().takeIf { it.isNotEmpty() },
                )
            },
        )

        if (canArchive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.pill)
                    .background(
                        if (confirmingArchive) (semanticColors.expense.bg ?: colors.primarySoft) else colors.surfaceVariant,
                        NoMoneyTheme.shapes.pill,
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
private fun AccountColorPickerRow(
    selectedColorKey: String?,
    onSelect: (String?) -> Unit,
) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        BasicText(text = "COLOR", style = typography.monoLabel.copy(color = colors.onSurfaceVariant))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            // Neutral default option
            val neutralSelected = selectedColorKey == null
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceVariant, CircleShape)
                    .then(
                        if (neutralSelected) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier,
                    )
                    .clickable { onSelect(null) },
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "—",
                    style = typography.monoLabel.copy(fontSize = 10.sp, color = colors.onSurfaceVariant),
                )
            }
            entitySwatches.forEach { swatch ->
                val isSelected = selectedColorKey == swatch.key
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(swatch.swatch, CircleShape)
                        .then(
                            if (isSelected) Modifier.border(2.dp, colors.onSurface, CircleShape) else Modifier,
                        )
                        .clickable { onSelect(swatch.key) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(onColorFor(swatch.swatch), CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NothingSelectablePill(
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
            .background(if (selected) colors.surface3.copy(alpha = 0.70f) else colors.surfaceVariant.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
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

@Composable
private fun NothingPrimaryCta(label: String, onClick: () -> Unit) {
    val colors = NoMoneyTheme.colors
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NoMoneyTheme.shapes.pill)
            .background(colors.primary.copy(alpha = 0.70f), NoMoneyTheme.shapes.pill)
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
    AccountType.CARD -> PhosphorIcons.Regular.CreditCard
    AccountType.SAVINGS -> PhosphorIcons.Regular.PiggyBank
    AccountType.CREDIT_CARD_RESERVED -> PhosphorIcons.Regular.CreditCard
}

private fun labelFor(type: AccountType): String = when (type) {
    AccountType.CASH -> "EFECTIVO"
    AccountType.BANK -> "BANCO"
    AccountType.CARD -> "TARJETA"
    AccountType.SAVINGS -> "AHORRO"
    AccountType.CREDIT_CARD_RESERVED -> "CRÉDITO"
}
