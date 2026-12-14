package com.myfinances.android.widget

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.android.preferences.AppPreferences
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.surface.NothingSurfaceStyle
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.feature.settings.AppThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/** Calibrated to match [ConverterWidget]'s `12dp` tiled dot-matrix surface texture. */
private val dialogDotGridPitch = 12.dp

/** Calibrated circular dot radius matching `nothing_dot_tile.png` (`4.5px @ xxhdpi`). */
private val dialogDotGridRadius = 0.75.dp

/** Dimmed backdrop opacity over the launcher for clean contrast while the pop-up is focused. */
private const val DIALOG_SCRIM_ALPHA = 0.72f

/** Header indicator dot matching [ConverterWidget]'s `6dp` indicator. */
private val headerIndicatorDotSize = 6.dp

/** Active currency dot indicator beneath the selected currency label. */
private val activeTabDotSize = 4.dp

/** Circular hardware confirm disc echoing the widget's circular swap disc. */
private val confirmDiscSize = 44.dp

private data class DialogRateTable(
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
        return (amount * fromVes).divide(toVes, sharedCalcMode)
    }
}

private data class DialogConvertedItem(
    val code: String,
    val symbol: String,
    val formatted: String,
    val clipboardValue: String,
)

/**
 * Nothing OS pop-up over the launcher synced to [ConverterWidget]'s configured background
 * color and opacity (85% floor): built-in calculator keypad shared with Quick Entry
 * (`÷ × − +`, `1-2-3` top row) so the Android keyboard never appears, live converted
 * readouts with 1-tap clipboard copy, and a circular confirm disc.
 */
class ConverterAmountDialogActivity : ComponentActivity() {

    companion object {
        const val EXTRA_CURRENCY_CODE = "conv_currency_code"
        const val EXTRA_INITIAL_AMOUNT = "conv_initial_amount"
        const val EXTRA_BG_PRESET_ID = "conv_bg_preset_id"
        const val EXTRA_OPACITY_PERCENT = "conv_opacity_pct"
    }

    private val appPreferences: AppPreferences by inject()
    private val quoteRepository: ExchangeRateQuoteRepository by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialCode = intent?.getStringExtra(EXTRA_CURRENCY_CODE) ?: "USD"
        val initialRaw = intent?.getStringExtra(EXTRA_INITIAL_AMOUNT).orEmpty().ifBlank { "0" }
        val initialPresetId = intent?.getStringExtra(EXTRA_BG_PRESET_ID)
        val hasOpacityExtra = intent?.hasExtra(EXTRA_OPACITY_PERCENT) == true
        val initialOpacity = if (hasOpacityExtra) {
            intent.getIntExtra(EXTRA_OPACITY_PERCENT, DEFAULT_WIDGET_OPACITY_PERCENT)
        } else {
            DEFAULT_WIDGET_OPACITY_PERCENT
        }

        setContent {
            val themeMode by appPreferences.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }

            BiyuyoTheme(darkTheme = darkTheme, surfaceStyle = NothingSurfaceStyle) {
                val colors = BiyuyoTheme.colors
                val semanticColors = BiyuyoTheme.semanticColors
                val spacing = BiyuyoTheme.spacing
                val typography = BiyuyoTheme.typography
                val scope = rememberCoroutineScope()

                var widgetPreset by remember { mutableStateOf(WidgetBgPreset.fromId(initialPresetId)) }
                var widgetOpacity by remember { mutableStateOf(initialOpacity) }
                var rateTable by remember { mutableStateOf(DialogRateTable()) }
                var currencyCode by remember { mutableStateOf(initialCode) }
                var copiedFeedback by remember { mutableStateOf<String?>(null) }
                var expression by remember { mutableStateOf(initialRaw) }

                LaunchedEffect(Unit) {
                    if (initialPresetId.isNullOrBlank() || !hasOpacityExtra) {
                        val (preset, opacity) = ConverterWidget.readAppearance(applicationContext)
                        if (initialPresetId.isNullOrBlank()) widgetPreset = preset
                        if (!hasOpacityExtra) widgetOpacity = opacity
                    }
                    rateTable = runCatching {
                        val quotes = quoteRepository.getAllQuotes().first()
                        val bcv = quotes.filter { it.sourceId == "default-bcv" }.maxByOrNull { it.effectiveDate }
                        val eur = quotes.filter { it.sourceId == "default-eur-bcv" }.maxByOrNull { it.effectiveDate }
                        val usdt = quotes.filter { it.sourceId == "default-binance-usdt" }.maxByOrNull { it.effectiveDate }
                            ?: quotes.filter { it.sourceId == "default-paralelo" }.maxByOrNull { it.effectiveDate }
                        DialogRateTable(bcvUsd = bcv?.rate, bcvEur = eur?.rate, usdt = usdt?.rate)
                    }.getOrDefault(DialogRateTable())
                }

                LaunchedEffect(copiedFeedback) {
                    if (copiedFeedback != null) {
                        delay(1500L)
                        copiedFeedback = null
                    }
                }

                val evaluated = remember(expression) { evaluateCalculatorExpression(expression) }
                val parsedAmount = evaluated ?: BigDecimal.ZERO
                val hasOperatorInExpr = remember(expression) {
                    expression.any { it == '+' || it == '-' || it == '×' || it == '÷' }
                }

                fun submit() {
                    val amount = evaluated
                    scope.launch {
                        if (amount == null || amount <= BigDecimal.ZERO) {
                            ConverterWidget.applyAmountAcrossWidgets(
                                context = applicationContext,
                                currencyCode = currencyCode,
                                rawAmount = null,
                                resetToDefault = true,
                            )
                        } else {
                            ConverterWidget.applyAmountAcrossWidgets(
                                context = applicationContext,
                                currencyCode = currencyCode,
                                rawAmount = amount.formatPlainCalculatorResult(),
                                resetToDefault = false,
                            )
                        }
                        finish()
                    }
                }

                fun copyText(label: String, value: String, feedback: String) {
                    if (value.isBlank()) return
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
                    copiedFeedback = feedback
                }

                val palette = resolveOpaqueWidgetDialogPalette(
                    preset = widgetPreset,
                    systemDark = systemDark,
                    themeColors = colors,
                    incomeColor = semanticColors.income.fg,
                )
                val dialogAlpha = resolveDialogSurfaceAlpha(widgetOpacity)
                val keyTileBg = palette.ink.copy(alpha = 0.08f)
                val keyUtilityBg = palette.ink.copy(alpha = 0.14f)

                val technicalTag = when (currencyCode) {
                    "VES" -> "VES / BS"
                    "USDT" -> "USDT / P2P"
                    "EUR" -> "EUR / BCV"
                    else -> "USD / BCV"
                }
                val symbol = dialogCurrencySymbol(currencyCode)
                val heroNumber = evaluated?.formatDialogMoney() ?: expression

                val allCodes = listOf("USD", "VES", "USDT", "EUR")
                val convertedItems = remember(parsedAmount, currencyCode, rateTable) {
                    allCodes.filter { it != currencyCode }.map { target ->
                        val converted = rateTable.convert(parsedAmount, currencyCode, target)
                        DialogConvertedItem(
                            code = target,
                            symbol = dialogCurrencySymbol(target),
                            formatted = converted?.formatDialogMoney() ?: "--.--",
                            clipboardValue = converted?.formatClipboardDecimal() ?: "",
                        )
                    }
                }
                val canCopyWritten = evaluated != null && evaluated > BigDecimal.ZERO

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.background.copy(alpha = DIALOG_SCRIM_ALPHA))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finish() },
                        )
                        .padding(horizontal = spacing.lg, vertical = spacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(BiyuyoTheme.shapes.card)
                            .background(
                                palette.surface.copy(alpha = dialogAlpha),
                                BiyuyoTheme.shapes.card,
                            )
                            .drawBehind {
                                val pitchPx = dialogDotGridPitch.toPx().coerceAtLeast(1f)
                                val radiusPx = dialogDotGridRadius.toPx()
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
                            .padding(horizontal = spacing.xl, vertical = spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        // Header — synced to ConverterWidget color
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(headerIndicatorDotSize)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                            Spacer(modifier = Modifier.width(spacing.xs))
                            BasicText(
                                text = "CONVERSOR",
                                style = typography.display.copy(
                                    fontSize = 13.sp,
                                    color = palette.ink,
                                ),
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            BasicText(
                                text = copiedFeedback ?: technicalTag,
                                style = typography.monoLabel.copy(
                                    fontSize = 9.5.sp,
                                    color = if (copiedFeedback != null) palette.incomeInk else palette.inkMuted,
                                ),
                            )
                        }

                        // Borderless Nothing currency selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            allCodes.forEach { code ->
                                val selected = currencyCode == code
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { currencyCode = code },
                                        )
                                        .padding(vertical = spacing.xs),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(spacing.xs),
                                ) {
                                    BasicText(
                                        text = code,
                                        style = typography.monoLabel.copy(
                                            fontSize = 10.5.sp,
                                            color = if (selected) palette.ink else palette.inkSubtle,
                                        ),
                                    )
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(activeTabDotSize)
                                                .clip(CircleShape)
                                                .background(palette.accent),
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(activeTabDotSize))
                                    }
                                }
                            }
                        }

                        // Hero Ndot57 amount readout fed by the calculator keypad
                        Column(
                            modifier = Modifier.fillMaxWidth(),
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
                                text = "$symbol $heroNumber",
                                style = typography.display.copy(
                                    fontSize = if (heroNumber.length <= 9) 34.sp else 26.sp,
                                    color = palette.ink,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        // Live converted outputs — tap any value to copy it
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            convertedItems.forEach { item ->
                                BasicText(
                                    text = "${item.symbol}${item.formatted}",
                                    style = typography.monoLabel.copy(
                                        fontSize = 9.5.sp,
                                        color = palette.inkMuted,
                                    ),
                                    modifier = Modifier
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                copyText("Monto convertido", item.clipboardValue, "✓ COPIADO ${item.code}")
                                            },
                                        )
                                        .padding(vertical = spacing.xs),
                                )
                            }
                        }

                        NothingCalculatorKeypad(
                            palette = palette,
                            digitBg = keyTileBg,
                            utilityBg = keyUtilityBg,
                            onKey = { key -> expression = applyCalculatorKey(expression, key) },
                        )

                        // Footer — CANCELAR on left, COPIAR written amount in center, circular ✓ disc on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = "CANCELAR",
                                style = typography.monoLabel.copy(
                                    fontSize = 10.sp,
                                    color = palette.inkMuted,
                                ),
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { finish() },
                                    )
                                    .padding(vertical = spacing.xs),
                            )

                            if (canCopyWritten) {
                                Row(
                                    modifier = Modifier
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                copyText(
                                                    "Monto",
                                                    evaluated.formatClipboardDecimal(),
                                                    "✓ COPIADO $currencyCode",
                                                )
                                            },
                                        )
                                        .padding(vertical = spacing.xs, horizontal = spacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                                ) {
                                    Canvas(modifier = Modifier.size(13.dp)) {
                                        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        drawRoundRect(
                                            color = palette.inkMuted,
                                            topLeft = Offset(size.width * 0.30f, size.height * 0.08f),
                                            size = Size(size.width * 0.62f, size.height * 0.68f),
                                            cornerRadius = CornerRadius(2.dp.toPx()),
                                            style = stroke,
                                        )
                                        drawRoundRect(
                                            color = palette.ink,
                                            topLeft = Offset(size.width * 0.08f, size.height * 0.24f),
                                            size = Size(size.width * 0.62f, size.height * 0.68f),
                                            cornerRadius = CornerRadius(2.dp.toPx()),
                                            style = stroke,
                                        )
                                    }
                                    BasicText(
                                        text = "COPIAR",
                                        style = typography.monoLabel.copy(
                                            fontSize = 10.sp,
                                            color = palette.ink,
                                        ),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(confirmDiscSize)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                                    .clickable { submit() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.size(17.dp)) {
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

private fun dialogCurrencySymbol(code: String): String = when (code) {
    "VES" -> "Bs."
    "USDT" -> "₮"
    "EUR" -> "€"
    else -> "$"
}

private fun BigDecimal.formatClipboardDecimal(): String {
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
    return "$whole.$frac"
}

private fun BigDecimal.formatDialogMoney(): String {
    val plain = formatClipboardDecimal()
    val parts = plain.split('.', limit = 2)
    val digits = parts[0]
    val negative = digits.startsWith("-")
    val body = if (negative) digits.drop(1) else digits
    val grouped = if (body.length <= 3) {
        digits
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
    return "$grouped.${parts[1]}"
}
