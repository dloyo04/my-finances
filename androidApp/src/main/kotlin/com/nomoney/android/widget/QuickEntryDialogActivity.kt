package com.nomoney.android.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.nomoney.android.feedback.AndroidNoMoneyFeedback
import com.nomoney.android.feedback.NoMoneyFeedbackBanner
import com.nomoney.android.notifications.NoMoneyAlertEvaluator
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.android.preferences.AppPreferences
import com.nomoney.android.glyph.NoMoneyAppGlyphController
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.categorization.domain.CategoryTreeService
import com.nomoney.categorization.repository.CategoryRepository
import com.nomoney.categorization.usecase.CreateCategoryUseCase
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.surface.NothingSurfaceStyle
import com.nomoney.exchange.repository.ExchangeRateQuoteRepository
import com.nomoney.feature.settings.AppThemeMode
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.BalanceService
import com.nomoney.ledger.domain.EntryType
import com.nomoney.ledger.domain.LedgerEntry
import com.nomoney.ledger.domain.Posting
import com.nomoney.ledger.domain.PostingWithArchiveFlag
import com.nomoney.ledger.repository.AccountRepository
import com.nomoney.ledger.repository.LedgerEntryRepository
import com.nomoney.ledger.usecase.CreateTransactionUseCase
import com.nomoney.ledger.usecase.CreateTransferResult
import com.nomoney.ledger.usecase.CreateTransferUseCase
import com.nomoney.ledger.usecase.TransferRequest
import com.nomoney.money.Money
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Calibrated dot-matrix pitch matching [QuickEntryWidget]. */
private val qeDotPitch = 12.dp

/** Calibrated dot-matrix radius matching [QuickEntryWidget]. */
private val qeDotRadius = 0.75.dp

/** Dimmed backdrop opacity over the launcher for crisp contrast. */
private const val QE_BACKDROP_ALPHA = 0.72f

/** Header red status dot matching the widget indicator. */
private val qeHeaderDot = 6.dp

/** Active tab dot beneath GASTO / INGRESO / TRANSFER. */
private val qeTabDot = 4.dp

/** Height of the top math operator row (`÷ × − +`). */
private val qeOperatorKeyHeight = 38.dp

/** Height of each numeric keypad row (`1-2-3`, etc.). */
private val qeCalcKeyHeight = 46.dp

/** Tactile circular confirm disc diameter. */
private val qeConfirmDisc = 46.dp

/** Maximum height of the in-popup searchable category or account picker list. */
private val qePickerMaxHeight = 264.dp

private val qeCalcMode = DecimalMode(
    decimalPrecision = 12,
    roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
)

private enum class QuickDialogMode(val label: String) {
    EXPENSE("GASTO"),
    INCOME("INGRESO"),
    TRANSFER("TRANSFER"),
}

private enum class QuickPopupSheet {
    KEYPAD,
    SOURCE_ACCOUNT,
    DEST_ACCOUNT,
    CATEGORY,
}

private data class AccountWithBalance(
    val account: Account,
    val balance: BigDecimal,
)

private data class QuickTransferRateTable(
    val bcvUsd: BigDecimal? = null,
    val bcvEur: BigDecimal? = null,
    val usdt: BigDecimal? = null,
) {
    fun vesPerUnit(code: String): BigDecimal? = when (code) {
        "VES" -> BigDecimal.ONE
        "USD" -> bcvUsd?.takeIf { it > BigDecimal.ZERO }
        "EUR" -> bcvEur?.takeIf { it > BigDecimal.ZERO }
        "USDT" -> usdt?.takeIf { it > BigDecimal.ZERO }
        else -> null
    }

    fun convert(amount: BigDecimal, from: String, to: String): BigDecimal? {
        if (from == to) return amount
        val fromVes = vesPerUnit(from) ?: return null
        val toVes = vesPerUnit(to) ?: return null
        if (toVes <= BigDecimal.ZERO) return null
        return (amount * fromVes).divide(toVes, qeCalcMode)
    }
}

/**
 * Full-featured Nothing OS Quick Entry Pop-Up launched from the compact 2×2 [QuickEntryWidget]:
 * - Synced to the widget's configured background color & opacity (minimum 85% floor).
 * - Built-in Nothing OS calculator keypad (`÷ × − +`, `1-2-3` top row) so the Android device
 *   keyboard never crowds the screen unless typing a note or searching categories.
 * - Supports Expense, Income, and Transfer (including live cross-currency conversion).
 * - Dedicated scrollable Account picker (with live balances) and searchable 2-column Category
 *   picker with 1-tap inline category creation.
 */
@OptIn(ExperimentalUuidApi::class)
class QuickEntryDialogActivity : ComponentActivity() {

    companion object {
        const val EXTRA_BG_PRESET_ID = "qe_dialog_bg_preset_id"
        const val EXTRA_OPACITY_PERCENT = "qe_dialog_opacity_pct"
    }

    private val appPreferences: AppPreferences by inject()
    private val categoryRepository: CategoryRepository by inject()
    private val accountRepository: AccountRepository by inject()
    private val ledgerEntryRepository: LedgerEntryRepository by inject()
    private val balanceService: BalanceService by inject()
    private val quoteRepository: ExchangeRateQuoteRepository by inject()
    private val createCategoryUseCase: CreateCategoryUseCase by inject()
    private val createTransactionUseCase: CreateTransactionUseCase by inject()
    private val createTransferUseCase: CreateTransferUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialPresetId = intent?.getStringExtra(EXTRA_BG_PRESET_ID)
        val hasOpacityExtra = intent?.hasExtra(EXTRA_OPACITY_PERCENT) == true
        val initialOpacity = if (hasOpacityExtra) {
            intent.getIntExtra(EXTRA_OPACITY_PERCENT, DEFAULT_WIDGET_OPACITY_PERCENT)
        } else {
            DEFAULT_WIDGET_OPACITY_PERCENT
        }

        setContent {
            val themeMode by appPreferences.themeMode.collectAsStateWithLifecycle()
            val activeProfileId by appPreferences.activeProfileId.collectAsStateWithLifecycle()
            val favoriteAccountId by appPreferences.favoriteAccountId.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }

            NoMoneyTheme(darkTheme = darkTheme, surfaceStyle = NothingSurfaceStyle) {
                val colors = NoMoneyTheme.colors
                val semanticColors = NoMoneyTheme.semanticColors
                val spacing = NoMoneyTheme.spacing
                val typography = NoMoneyTheme.typography
                val scope = rememberCoroutineScope()
                val feedback = remember {
                    AndroidNoMoneyFeedback(
                        context = applicationContext,
                        useSystemToast = false,
                        soundStyleProvider = { appPreferences.feedbackSoundStyle.value },
                        systemToneUriProvider = { appPreferences.systemToneUri.value },
                    )
                }
                val activeFeedbackBanner by feedback.banner.collectAsStateWithLifecycle()

                var widgetPreset by remember { mutableStateOf(WidgetBgPreset.fromId(initialPresetId)) }
                var widgetOpacity by remember { mutableStateOf(initialOpacity) }
                var mode by remember { mutableStateOf(QuickDialogMode.EXPENSE) }
                var activeSheet by remember { mutableStateOf(QuickPopupSheet.KEYPAD) }

                var expression by remember { mutableStateOf("0") }
                var noteText by remember { mutableStateOf("") }
                var categorySearch by remember { mutableStateOf("") }
                var categoryParentId by remember { mutableStateOf<String?>(null) }
                val categoryTree = remember { CategoryTreeService() }

                var allCategories by remember { mutableStateOf<List<Category>>(emptyList()) }
                var accountsWithBalances by remember { mutableStateOf<List<AccountWithBalance>>(emptyList()) }
                var rateTable by remember { mutableStateOf(QuickTransferRateTable()) }

                var selectedCategoryId by remember { mutableStateOf<String?>(null) }
                var sourceAccountId by remember { mutableStateOf<String?>(null) }
                var destAccountId by remember { mutableStateOf<String?>(null) }

                var errorMessage by remember { mutableStateOf<String?>(null) }
                var isSaving by remember { mutableStateOf(false) }
                var isCommitted by remember { mutableStateOf(false) }
                val attemptId = androidx.compose.runtime.saveable.rememberSaveable { Uuid.random().toString() }
                val attempt = remember(attemptId) {
                    WidgetSaveAttempt(attemptId) { ledgerEntryRepository.getById(it) != null }
                }

                BackHandler(enabled = isSaving) { }

                LaunchedEffect(Unit) {
                    if (initialPresetId.isNullOrBlank() || !hasOpacityExtra) {
                        val (preset, opacity) = QuickEntryWidget.readAppearance(applicationContext)
                        if (initialPresetId.isNullOrBlank()) widgetPreset = preset
                        if (!hasOpacityExtra) widgetOpacity = opacity
                    }
                    allCategories = runCatching { categoryRepository.getActive().first() }.getOrDefault(emptyList())
                    val activeAccounts = runCatching { accountRepository.getActive().first() }.getOrDefault(emptyList())
                    val allEntries = runCatching { ledgerEntryRepository.getAll().first() }.getOrDefault(emptyList())
                    val allPostings = allEntries.flatMap { entry ->
                        val archived = entry.archivedAt != null
                        entry.postings.map { posting -> PostingWithArchiveFlag(posting, archived) }
                    }
                    accountsWithBalances = activeAccounts.map { acc ->
                        val bal = runCatching {
                            balanceService.calculateBalance(acc, allPostings).amount
                        }.getOrDefault(acc.openingBalance.amount)
                        AccountWithBalance(account = acc, balance = bal)
                    }
                    rateTable = runCatching {
                        val quotes = quoteRepository.getAllQuotes().first()
                        val bcv = quotes.filter { it.sourceId == "default-bcv" }.maxByOrNull { it.effectiveDate }
                        val eur = quotes.filter { it.sourceId == "default-eur-bcv" }.maxByOrNull { it.effectiveDate }
                        val usdt = quotes.filter { it.sourceId == "default-binance-usdt" }.maxByOrNull { it.effectiveDate }
                            ?: quotes.filter { it.sourceId == "default-paralelo" }.maxByOrNull { it.effectiveDate }
                        QuickTransferRateTable(bcvUsd = bcv?.rate, bcvEur = eur?.rate, usdt = usdt?.rate)
                    }.getOrDefault(QuickTransferRateTable())
                }

                val palette = resolveOpaqueWidgetDialogPalette(
                    preset = widgetPreset,
                    systemDark = systemDark,
                    themeColors = colors,
                    incomeColor = semanticColors.income.fg,
                )
                val dialogAlpha = resolveDialogSurfaceAlpha(widgetOpacity)

                val scopedAccounts = remember(accountsWithBalances, activeProfileId) {
                    if (activeProfileId.isNullOrBlank()) {
                        accountsWithBalances
                    } else {
                        accountsWithBalances.filter { it.account.profileId == activeProfileId }
                    }
                }
                val sourceAccount = remember(scopedAccounts, sourceAccountId, favoriteAccountId) {
                    scopedAccounts.firstOrNull { it.account.id == sourceAccountId }
                        ?: scopedAccounts.firstOrNull { it.account.id == favoriteAccountId }
                        ?: scopedAccounts.firstOrNull()
                }
                val destAccount = remember(scopedAccounts, destAccountId, sourceAccount) {
                    scopedAccounts.firstOrNull { it.account.id == destAccountId && it.account.id != sourceAccount?.account?.id }
                        ?: scopedAccounts.firstOrNull { it.account.id != sourceAccount?.account?.id }
                }

                val activeKind = if (mode == QuickDialogMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
                val modeCategories = remember(allCategories, activeKind) {
                    allCategories.filter { it.kind == activeKind }
                }
                val resolvedCategory = remember(modeCategories, selectedCategoryId) {
                    modeCategories.firstOrNull { it.id == selectedCategoryId }
                        ?: categoryTree.childrenOf(modeCategories, null).firstOrNull()
                }

                val evaluatedAmount = remember(expression) { evaluateCalculatorExpression(expression) }
                val hasOperatorInExpr = remember(expression) {
                    expression.any { it == '+' || it == '-' || it == '×' || it == '÷' }
                }

                val activeCurrencyCode = sourceAccount?.account?.currency?.value ?: "USD"
                val activeSymbol = quickCurrencySymbol(activeCurrencyCode)
                val displayAmountNumber = if (evaluatedAmount != null) {
                    evaluatedAmount.formatQuickMoney()
                } else {
                    expression
                }
                val heroSign = when (mode) {
                    QuickDialogMode.EXPENSE -> "−"
                    QuickDialogMode.INCOME -> "+"
                    QuickDialogMode.TRANSFER -> "⇄"
                }
                val heroInk = when (mode) {
                    QuickDialogMode.INCOME -> palette.incomeInk
                    else -> palette.ink
                }

                // Live cross-currency transfer destination preview
                val crossCurrencyTransferDestAmount = remember(mode, evaluatedAmount, sourceAccount, destAccount, rateTable) {
                    if (mode != QuickDialogMode.TRANSFER || evaluatedAmount == null || evaluatedAmount <= BigDecimal.ZERO) {
                        null
                    } else {
                        val fromCode = sourceAccount?.account?.currency?.value ?: return@remember null
                        val toCode = destAccount?.account?.currency?.value ?: return@remember null
                        if (fromCode == toCode) null else rateTable.convert(evaluatedAmount, fromCode, toCode)
                    }
                }

                fun onCalcKey(key: String) {
                    errorMessage = null
                    expression = applyCalculatorKey(expression, key)
                }

                fun createInlineCategory(nameRaw: String) {
                    val trimmed = nameRaw.trim()
                    if (trimmed.isEmpty() || isSaving) return
                    scope.launch {
                        val newId = "ucat-" + Clock.System.now().toEpochMilliseconds().toString(36) +
                            "-" + Random.nextInt(0x10000, 0xFFFFF).toString(16)
                        when (
                            createCategoryUseCase(
                                id = newId,
                                name = trimmed,
                                parentId = null,
                                kind = activeKind,
                                icon = null,
                                color = null,
                            )
                        ) {
                            is CreateCategoryUseCase.Result.Created -> {
                                allCategories = runCatching { categoryRepository.getActive().first() }
                                    .getOrDefault(allCategories)
                                val currentKind = if (mode == QuickDialogMode.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
                                if (mode != QuickDialogMode.TRANSFER && currentKind == activeKind) {
                                    selectedCategoryId = newId
                                    categoryParentId = null
                                    categorySearch = ""
                                    activeSheet = QuickPopupSheet.KEYPAD
                                    errorMessage = null
                                }
                                feedback.success("Categoría creada")
                            }

                            CreateCategoryUseCase.Result.DuplicateSiblingName -> {
                                errorMessage = "YA EXISTE ESA CATEGORÍA"
                                feedback.error("Ya existe esa categoría")
                            }

                            else -> {
                                errorMessage = "NO SE PUDO CREAR"
                                feedback.error("No se pudo crear la categoría")
                            }
                        }
                    }
                }

                fun saveRecord() {
                    if (isSaving || isCommitted) return
                    val amount = evaluateCalculatorExpression(expression)
                    if (amount == null || amount <= BigDecimal.ZERO) {
                        errorMessage = "INGRESA UN MONTO"
                        feedback.error("Ingresa un monto")
                        return
                    }
                    val src = sourceAccount?.account
                    if (src == null) {
                        errorMessage = "NO HAY CUENTAS EN EL PERFIL ACTUAL"
                        feedback.error("No hay cuentas en el perfil actual")
                        return
                    }

                    val cleanNote = noteText.trim().takeIf { it.isNotEmpty() }
                    isSaving = true

                    scope.launch {
                        try {
                        if (mode == QuickDialogMode.TRANSFER) {
                            val dst = destAccount?.account
                            if (dst == null || dst.id == src.id) {
                                isSaving = false
                                errorMessage = "ELIGE OTRA CUENTA DESTINO"
                                return@launch
                            }
                            val convertedDest = if (src.currency == dst.currency) {
                                null
                            } else {
                                val converted = rateTable.convert(amount, src.currency.value, dst.currency.value)
                                if (converted == null) {
                                    isSaving = false
                                    errorMessage = "SIN TASA PARA CONVERTIR"
                                    return@launch
                                }
                                Money(
                                    converted.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO),
                                    dst.currency,
                                )
                            }
                            val now = Clock.System.now()
                            val request = TransferRequest(
                                    id = attemptId,
                                    sourceAccountId = src.id,
                                    destinationAccountId = dst.id,
                                    sourceAmount = Money(
                                        amount.roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO),
                                        src.currency,
                                    ),
                                    destinationCurrency = dst.currency,
                                    destinationAmount = convertedDest,
                                    occurredAt = now,
                                    recordedAt = now,
                                    payee = cleanNote ?: "${src.name} → ${dst.name}",
                                    note = cleanNote,
                                    sourcePostingId = Uuid.random().toString(),
                                    destinationPostingId = Uuid.random().toString(),
                                )
                            val result = attempt.submit { createTransferUseCase(request) is CreateTransferResult.Created }
                            if (result == WidgetSaveResult.ALREADY_SAVED) {
                                isCommitted = true
                                finish()
                                return@launch
                            }
                            if (result == WidgetSaveResult.SAVED) {
                                isCommitted = true
                                val summary = "⇄ $activeSymbol ${amount.formatQuickMoney()}"
                                feedback.success("Transferencia: $activeSymbol ${amount.formatQuickMoney()}")
                                NoMoneyAppGlyphController.playSavedFeedback(applicationContext)
                                QuickEntryWidget.recordSavedEntryAcrossWidgets(
                                    context = applicationContext,
                                    isIncome = false,
                                    summaryText = summary,
                                )
                                delay(750L)
                                finish()
                            } else {
                                isSaving = false
                                errorMessage = "ERROR EN TRANSFERENCIA"
                                feedback.error("Error en transferencia")
                            }
                        } else {
                            val isIncome = mode == QuickDialogMode.INCOME
                            val entryType = if (isIncome) EntryType.INCOME else EntryType.EXPENSE
                            val roundedAmount = amount.roundToDigitPositionAfterDecimalPoint(
                                2,
                                RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
                            )
                            val postingAmount = if (isIncome) roundedAmount else roundedAmount.negate()
                            val now = Clock.System.now()
                            val entryId = attemptId
                            val entry = LedgerEntry(
                                id = entryId,
                                entryType = entryType,
                                postings = listOf(
                                    Posting(
                                        id = Uuid.random().toString(),
                                        ledgerEntryId = entryId,
                                        accountId = src.id,
                                        amount = postingAmount,
                                        currency = src.currency,
                                    ),
                                ),
                                occurredAt = now,
                                recordedAt = now,
                                payee = cleanNote ?: resolvedCategory?.name,
                                note = cleanNote,
                                categoryId = resolvedCategory?.id,
                            )
                            val result = attempt.submit {
                                createTransactionUseCase(entry)
                                true
                            }
                            if (result == WidgetSaveResult.ALREADY_SAVED) {
                                isCommitted = true
                                finish()
                                return@launch
                            }
                            run {
                                isCommitted = true
                                val sign = if (isIncome) "+" else "−"
                                val formatted = "$sign $activeSymbol ${roundedAmount.formatQuickMoney()}"
                                val kindLabel = if (isIncome) "Ingreso registrado" else "Gasto registrado"
                                feedback.success("$kindLabel: $formatted")
                                NoMoneyAppGlyphController.playSavedFeedback(applicationContext)
                                QuickEntryWidget.recordSavedEntryAcrossWidgets(
                                    context = applicationContext,
                                    isIncome = isIncome,
                                    summaryText = formatted,
                                    categoryId = resolvedCategory?.id,
                                )
                                NoMoneyAlertEvaluator.evaluateAsync(applicationContext)
                                delay(750L)
                                finish()
                            }
                        }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            isSaving = false
                            if (isCommitted) {
                                errorMessage = "GUARDADO; NO SE COMPLETÓ LA ACTUALIZACIÓN"
                                feedback.error("Guardado, pero no se completó la actualización")
                            } else {
                                errorMessage = "ERROR AL GUARDAR"
                                feedback.error("Error al guardar")
                            }
                        }
                    }
                }

                val keyTileBg = palette.ink.copy(alpha = 0.08f)
                val keyUtilityBg = palette.ink.copy(alpha = 0.14f)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background.copy(alpha = QE_BACKDROP_ALPHA))
                        .imePadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { if (!isSaving) finish() },
                        )
                        .padding(horizontal = spacing.lg, vertical = spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    NoMoneyFeedbackBanner(
                        message = activeFeedbackBanner,
                        onDismiss = feedback::dismissBanner,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(NoMoneyTheme.shapes.card)
                            .background(
                                palette.surface.copy(alpha = dialogAlpha),
                                NoMoneyTheme.shapes.card,
                            )
                            .drawBehind {
                                val pitchPx = qeDotPitch.toPx().coerceAtLeast(1f)
                                val radiusPx = qeDotRadius.toPx()
                                val start = pitchPx / 2f
                                var y = start
                                while (y < size.height) {
                                    var x = start
                                    while (x < size.width) {
                                        drawCircle(
                                            color = palette.dotGrid,
                                            radius = radiusPx,
                                            center = Offset(x, y),
                                        )
                                        x += pitchPx
                                    }
                                    y += pitchPx
                                }
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .padding(horizontal = spacing.xl, vertical = spacing.xl),
                        verticalArrangement = Arrangement.spacedBy(spacing.lg),
                    ) {
                        // Header: red dot + REGISTRO on left; 3-mode selector (GASTO / INGRESO / TRANSFER) on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(qeHeaderDot)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                            Spacer(modifier = Modifier.width(spacing.xs))
                            BasicText(
                                text = "REGISTRO",
                                style = typography.display.copy(
                                    fontSize = 13.sp,
                                    color = palette.ink,
                                ),
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                QuickDialogMode.entries.forEach { tab ->
                                    val selected = mode == tab
                                    val tabColor = when {
                                        selected && tab == QuickDialogMode.INCOME -> palette.incomeInk
                                        selected -> palette.ink
                                        else -> palette.inkSubtle
                                    }
                                    Column(
                                        modifier = Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                if (mode != tab) {
                                                    selectedCategoryId = null
                                                    categoryParentId = null
                                                    categorySearch = ""
                                                }
                                                mode = tab
                                                activeSheet = QuickPopupSheet.KEYPAD
                                                errorMessage = null
                                            },
                                        ),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(spacing.xs),
                                    ) {
                                        BasicText(
                                            text = tab.label,
                                            style = typography.monoLabel.copy(
                                                fontSize = 9.5.sp,
                                                color = tabColor,
                                            ),
                                        )
                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(qeTabDot)
                                                    .clip(CircleShape)
                                                    .background(palette.accent),
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.size(qeTabDot))
                                        }
                                    }
                                }
                            }
                        }

                        // Hero Ndot57 Amount Readout + live expression / transfer conversion + flat note
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { activeSheet = QuickPopupSheet.KEYPAD },
                                )
                                .padding(vertical = spacing.xs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(spacing.xs),
                        ) {
                            if (hasOperatorInExpr) {
                                BasicText(
                                    text = expression,
                                    style = typography.monoLabel.copy(
                                        fontSize = 11.sp,
                                        color = palette.inkMuted,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicText(
                                text = "$heroSign $activeSymbol $displayAmountNumber",
                                style = typography.display.copy(
                                    fontSize = if (displayAmountNumber.length <= 9) 34.sp else 26.sp,
                                    color = heroInk,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (crossCurrencyTransferDestAmount != null && destAccount != null) {
                                val dstSym = quickCurrencySymbol(destAccount.account.currency.value)
                                BasicText(
                                    text = "≈ $dstSym ${crossCurrencyTransferDestAmount.formatQuickMoney()} en ${destAccount.account.name}",
                                    style = typography.monoLabel.copy(
                                        fontSize = 9.5.sp,
                                        color = palette.inkMuted,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = noteText,
                                onValueChange = { noteText = it.take(40) },
                                singleLine = true,
                                cursorBrush = SolidColor(palette.accent),
                                textStyle = typography.caption.copy(
                                    fontSize = 11.5.sp,
                                    color = palette.inkMuted,
                                    textAlign = TextAlign.Center,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = spacing.xs),
                                decorationBox = { inner ->
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (noteText.isEmpty()) {
                                            BasicText(
                                                text = "Nota opcional...",
                                                style = typography.caption.copy(
                                                    fontSize = 11.5.sp,
                                                    color = palette.inkSubtle,
                                                ),
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                        }

                        // Tappable Selector Row: Account + Category (or Source ⇄ Destination for Transfer)
                        if (mode == QuickDialogMode.TRANSFER) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                QuickSelectorChip(
                                    label = "DE",
                                    value = sourceAccount?.let { "${it.account.name} · ${it.account.currency.value}" } ?: "Elegir",
                                    active = activeSheet == QuickPopupSheet.SOURCE_ACCOUNT,
                                    palette = palette,
                                    bgColor = keyTileBg,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeSheet = if (activeSheet == QuickPopupSheet.SOURCE_ACCOUNT) {
                                            QuickPopupSheet.KEYPAD
                                        } else {
                                            QuickPopupSheet.SOURCE_ACCOUNT
                                        }
                                    },
                                )
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(keyUtilityBg)
                                        .clickable {
                                            val oldSrc = sourceAccount?.account?.id
                                            val oldDst = destAccount?.account?.id
                                            if (oldSrc != null && oldDst != null) {
                                                sourceAccountId = oldDst
                                                destAccountId = oldSrc
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = "⇄",
                                        style = typography.bodyStrong.copy(fontSize = 14.sp, color = palette.ink),
                                    )
                                }
                                QuickSelectorChip(
                                    label = "A",
                                    value = destAccount?.let { "${it.account.name} · ${it.account.currency.value}" } ?: "Elegir",
                                    active = activeSheet == QuickPopupSheet.DEST_ACCOUNT,
                                    palette = palette,
                                    bgColor = keyTileBg,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeSheet = if (activeSheet == QuickPopupSheet.DEST_ACCOUNT) {
                                            QuickPopupSheet.KEYPAD
                                        } else {
                                            QuickPopupSheet.DEST_ACCOUNT
                                        }
                                    },
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            ) {
                                QuickSelectorChip(
                                    label = "CUENTA",
                                    value = sourceAccount?.let { "${it.account.name} · ${it.account.currency.value}" } ?: "Sin cuenta",
                                    active = activeSheet == QuickPopupSheet.SOURCE_ACCOUNT,
                                    palette = palette,
                                    bgColor = keyTileBg,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        activeSheet = if (activeSheet == QuickPopupSheet.SOURCE_ACCOUNT) {
                                            QuickPopupSheet.KEYPAD
                                        } else {
                                            QuickPopupSheet.SOURCE_ACCOUNT
                                        }
                                    },
                                )
                                QuickSelectorChip(
                                    label = "CATEGORÍA",
                                    value = resolvedCategory?.name ?: "Sin categoría",
                                    active = activeSheet == QuickPopupSheet.CATEGORY,
                                    palette = palette,
                                    bgColor = keyTileBg,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        categorySearch = ""
                                        categoryParentId = null
                                        activeSheet = if (activeSheet == QuickPopupSheet.CATEGORY) {
                                            QuickPopupSheet.KEYPAD
                                        } else {
                                            QuickPopupSheet.CATEGORY
                                        }
                                    },
                                )
                            }
                        }

                        // Lower Interactive Body: Calculator Keypad OR Account Picker OR Searchable Category Picker
                        when (activeSheet) {
                            QuickPopupSheet.SOURCE_ACCOUNT,
                            QuickPopupSheet.DEST_ACCOUNT,
                            -> {
                                val pickingDest = activeSheet == QuickPopupSheet.DEST_ACCOUNT
                                val selectedId = if (pickingDest) destAccount?.account?.id else sourceAccount?.account?.id
                                AccountPickerPanel(
                                    accounts = scopedAccounts,
                                    selectedAccountId = selectedId,
                                    palette = palette,
                                    tileBg = keyTileBg,
                                    activeBg = keyUtilityBg,
                                    onSelect = { chosen ->
                                        if (pickingDest) {
                                            destAccountId = chosen.account.id
                                            if (sourceAccount?.account?.id == chosen.account.id) {
                                                sourceAccountId = scopedAccounts.firstOrNull { it.account.id != chosen.account.id }?.account?.id
                                            }
                                        } else {
                                            sourceAccountId = chosen.account.id
                                            if (destAccount?.account?.id == chosen.account.id) {
                                                destAccountId = scopedAccounts.firstOrNull { it.account.id != chosen.account.id }?.account?.id
                                            }
                                        }
                                        activeSheet = QuickPopupSheet.KEYPAD
                                    },
                                )
                            }

                            QuickPopupSheet.CATEGORY -> {
                                SearchableCategoryPickerPanel(
                                    categories = modeCategories,
                                    selectedCategoryId = resolvedCategory?.id,
                                    parentId = categoryParentId,
                                    tree = categoryTree,
                                    query = categorySearch,
                                    palette = palette,
                                    tileBg = keyTileBg,
                                    activeBg = keyUtilityBg,
                                    onQueryChange = {
                                        categorySearch = it.take(24)
                                        errorMessage = null
                                    },
                                    onSelect = { cat ->
                                        selectedCategoryId = cat.id
                                        categorySearch = ""
                                        if (categoryTree.childrenOf(modeCategories, cat.id).isNotEmpty()) {
                                            categoryParentId = cat.id
                                        } else {
                                            activeSheet = QuickPopupSheet.KEYPAD
                                        }
                                    },
                                    onSelectParent = {
                                        selectedCategoryId = categoryParentId
                                        categorySearch = ""
                                        activeSheet = QuickPopupSheet.KEYPAD
                                    },
                                    onBack = {
                                        val parent = modeCategories.firstOrNull { it.id == categoryParentId }
                                        categoryParentId = parent?.parentId
                                        selectedCategoryId = categoryParentId
                                        categorySearch = ""
                                    },
                                    onCreateNew = { name -> createInlineCategory(name) },
                                )
                            }

                            QuickPopupSheet.KEYPAD -> {
                                NothingCalculatorKeypad(
                                    palette = palette,
                                    digitBg = keyTileBg,
                                    utilityBg = keyUtilityBg,
                                    onKey = ::onCalcKey,
                                )
                            }
                        }

                        if (errorMessage != null) {
                            BasicText(
                                text = errorMessage.orEmpty(),
                                style = typography.monoLabel.copy(
                                    fontSize = 9.5.sp,
                                    color = palette.accent,
                                ),
                            )
                        }

                        // Footer — flat CANCELAR on left, Signal Red circular ✓ confirm disc on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = if (activeSheet == QuickPopupSheet.KEYPAD) "CANCELAR" else "‹ TECLADO",
                                style = typography.monoLabel.copy(
                                    fontSize = 10.sp,
                                    color = palette.inkMuted,
                                ),
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {
                                            if (isSaving) return@clickable
                                            if (activeSheet != QuickPopupSheet.KEYPAD) {
                                                activeSheet = QuickPopupSheet.KEYPAD
                                            } else {
                                                finish()
                                            }
                                        },
                                    )
                                    .padding(vertical = spacing.xs),
                            )

                            Box(
                                modifier = Modifier
                                    .size(qeConfirmDisc)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                                    .clickable(enabled = !isSaving && !isCommitted) { saveRecord() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.size(18.dp)) {
                                    val checkPath = Path().apply {
                                        moveTo(size.width * 0.16f, size.height * 0.54f)
                                        lineTo(size.width * 0.42f, size.height * 0.78f)
                                        lineTo(size.width * 0.86f, size.height * 0.24f)
                                    }
                                    drawPath(
                                        path = checkPath,
                                        color = palette.onAccent,
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSelectorChip(
    label: String,
    value: String,
    active: Boolean,
    palette: OpaqueWidgetDialogPalette,
    bgColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    Column(
        modifier = modifier
            .clip(NoMoneyTheme.shapes.formCard)
            .background(if (active) palette.ink.copy(alpha = 0.16f) else bgColor, NoMoneyTheme.shapes.formCard)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.md, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicText(
                text = label,
                style = typography.monoLabel.copy(
                    fontSize = 8.5.sp,
                    color = if (active) palette.accent else palette.inkMuted,
                ),
            )
            BasicText(
                text = if (active) "▴" else "▾",
                style = typography.monoLabel.copy(
                    fontSize = 9.sp,
                    color = palette.inkMuted,
                ),
            )
        }
        BasicText(
            text = value,
            style = typography.bodyStrong.copy(
                fontSize = 12.sp,
                color = palette.ink,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AccountPickerPanel(
    accounts: List<AccountWithBalance>,
    selectedAccountId: String?,
    palette: OpaqueWidgetDialogPalette,
    tileBg: Color,
    activeBg: Color,
    onSelect: (AccountWithBalance) -> Unit,
) {
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = qePickerMaxHeight),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        items(accounts, key = { it.account.id }) { item ->
            val selected = item.account.id == selectedAccountId
            val sym = quickCurrencySymbol(item.account.currency.value)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NoMoneyTheme.shapes.formCard)
                    .background(if (selected) activeBg else tileBg, NoMoneyTheme.shapes.formCard)
                    .clickable { onSelect(item) }
                    .padding(horizontal = spacing.md, vertical = spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                    Spacer(modifier = Modifier.width(spacing.sm))
                }
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = item.account.name,
                        style = typography.bodyStrong.copy(fontSize = 12.5.sp, color = palette.ink),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    BasicText(
                        text = item.account.currency.value,
                        style = typography.monoLabel.copy(fontSize = 9.sp, color = palette.inkMuted),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.sm))
                BasicText(
                    text = "$sym ${item.balance.formatQuickMoney()}",
                    style = typography.monoLabel.copy(fontSize = 11.sp, color = palette.ink),
                )
            }
        }
    }
}

@Composable
private fun SearchableCategoryPickerPanel(
    categories: List<Category>,
    selectedCategoryId: String?,
    parentId: String?,
    tree: CategoryTreeService,
    query: String,
    palette: OpaqueWidgetDialogPalette,
    tileBg: Color,
    activeBg: Color,
    onQueryChange: (String) -> Unit,
    onSelect: (Category) -> Unit,
    onSelectParent: () -> Unit,
    onBack: () -> Unit,
    onCreateNew: (String) -> Unit,
) {
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography
    val motion = NoMoneyTheme.motion
    val trimmed = query.trim()
    val parent = categories.firstOrNull { it.id == parentId }
    val filtered = remember(categories, parentId, trimmed) {
        if (trimmed.isEmpty()) {
            tree.childrenOf(categories, parentId)
        } else {
            categories.filter { category ->
                tree.pathTo(categories, category).joinToString(" › ") { it.name }
                    .contains(trimmed, ignoreCase = true)
            }
        }
    }
    val exactMatchExists = remember(categories, trimmed) {
        trimmed.isNotEmpty() && tree.childrenOf(categories, null).any { it.name.equals(trimmed, ignoreCase = true) }
    }
    BackHandler(enabled = parentId != null || trimmed.isNotEmpty()) {
        if (trimmed.isNotEmpty()) onQueryChange("") else onBack()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        // Search / quick-create bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(NoMoneyTheme.shapes.pill)
                .background(tileBg, NoMoneyTheme.shapes.pill)
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (trimmed.isNotEmpty() && !exactMatchExists) onCreateNew(trimmed)
                    },
                ),
                cursorBrush = SolidColor(palette.accent),
                textStyle = typography.body.copy(fontSize = 12.5.sp, color = palette.ink),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        BasicText(
                            text = "Buscar o crear categoría...",
                            style = typography.body.copy(fontSize = 12.5.sp, color = palette.inkSubtle),
                        )
                    }
                    inner()
                },
            )
            if (trimmed.isNotEmpty() && !exactMatchExists) {
                BasicText(
                    text = "+ CREAR",
                    style = typography.monoLabel.copy(fontSize = 9.5.sp, color = palette.accent),
                    modifier = Modifier.clickable { onCreateNew(trimmed) },
                )
            }
        }

        if (parent != null && trimmed.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(
                    text = "‹ VOLVER",
                    style = typography.monoLabel.copy(color = palette.inkMuted),
                    modifier = Modifier.clickable(onClick = onBack).padding(vertical = spacing.xs),
                )
                BasicText(
                    text = "ELEGIR ${parent.name}",
                    style = typography.monoLabel.copy(color = palette.accent),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).clickable(onClick = onSelectParent).padding(vertical = spacing.xs),
                )
            }
        }

        val rows = remember(filtered) { filtered.chunked(2) }
        AnimatedContent(
            targetState = rows,
            transitionSpec = {
                fadeIn(tween(motion.quick, easing = motion.enter)) togetherWith
                    fadeOut(tween(motion.quick, easing = motion.exit))
            },
            label = "category navigation",
        ) { visibleRows ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = qePickerMaxHeight - 52.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            items(visibleRows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    pair.forEach { cat ->
                        val selected = cat.id == selectedCategoryId
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(NoMoneyTheme.shapes.formCard)
                                .background(if (selected) activeBg else tileBg, NoMoneyTheme.shapes.formCard)
                                .clickable { onSelect(cat) }
                                .padding(horizontal = spacing.md, vertical = spacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                )
                                Spacer(modifier = Modifier.width(spacing.xs))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = cat.name + if (tree.childrenOf(categories, cat.id).isNotEmpty()) " ›" else "",
                                    style = typography.bodyStrong.copy(
                                        fontSize = 11.5.sp,
                                        color = if (selected) palette.ink else palette.inkMuted,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (trimmed.isNotEmpty()) {
                                    val context = tree.pathTo(categories, cat).dropLast(1).joinToString(" › ") { it.name }
                                    if (context.isNotEmpty()) {
                                        BasicText(
                                            text = context,
                                            style = typography.caption.copy(color = palette.inkSubtle),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            if (filtered.isEmpty() && trimmed.isNotEmpty()) {
                item(key = "create_missing_cat") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(NoMoneyTheme.shapes.formCard)
                            .background(activeBg, NoMoneyTheme.shapes.formCard)
                            .clickable { onCreateNew(trimmed) }
                            .padding(vertical = spacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "+ CREAR \"$trimmed\"",
                            style = typography.monoLabel.copy(fontSize = 10.5.sp, color = palette.accent),
                        )
                    }
                }
            }
        }
        }
    }
}


private fun quickCurrencySymbol(code: String): String = when (code) {
    "VES" -> "Bs."
    "USDT" -> "₮"
    "EUR" -> "€"
    else -> "$"
}


private fun BigDecimal.formatQuickMoney(): String {
    val rounded = roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
    val plain = rounded.toPlainString()
    val dot = plain.indexOf('.')
    val whole = if (dot < 0) plain else plain.substring(0, dot)
    val frac = when {
        dot < 0 -> "00"
        plain.length - dot - 1 == 1 -> plain.substring(dot + 1) + "0"
        plain.length - dot - 1 > 2 -> plain.substring(dot + 1, dot + 3)
        else -> plain.substring(dot + 1)
    }
    val negative = whole.startsWith("-")
    val body = if (negative) whole.drop(1) else whole
    val grouped = if (body.length <= 3) {
        whole
    } else {
        buildString {
            if (negative) append('-')
            val head = body.length % 3
            if (head != 0) {
                append(body, 0, head)
                append(',')
            }
            var i = head
            while (i < body.length) {
                append(body, i, i + 3)
                if (i + 3 < body.length) append(',')
                i += 3
            }
        }
    }
    return "$grouped.$frac"
}
