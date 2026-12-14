package com.myfinances.android.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.android.R
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.exchange.sync.ExchangeRateSyncManager
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.koin.core.context.GlobalContext

private val CONV_BASE_CURRENCY_KEY = stringPreferencesKey("conv_v3_base_currency")
private val CONV_LAST_SWAP_KEY = stringPreferencesKey("conv_v3_last_swap_currency")
private val CONV_RAW_INPUT_KEY = stringPreferencesKey("conv_v3_raw_input")
private val CONV_IS_CUSTOM_KEY = booleanPreferencesKey("conv_v3_is_custom")

private val TARGET_CODE_PARAM = ActionParameters.Key<String>("target_code")
private val TARGET_VALUE_PARAM = ActionParameters.Key<String>("target_value")

private val widgetCalcMode = DecimalMode(
    decimalPrecision = 12,
    roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
)

private enum class WidgetCurrency(
    val code: String,
    val symbol: String,
    val tag: String,
    val shortTag: String,
) {
    USD(code = "USD", symbol = "$", tag = "USD / BCV", shortTag = "USD"),
    VES(code = "VES", symbol = "Bs.", tag = "VES / BS", shortTag = "VES"),
    USDT(code = "USDT", symbol = "₮", tag = "USDT / P2P", shortTag = "USDT"),
    EUR(code = "EUR", symbol = "€", tag = "EUR / BCV", shortTag = "EUR"),
    ;

    companion object {
        fun fromCode(code: String?): WidgetCurrency =
            entries.firstOrNull { it.code == code } ?: USD
    }
}

private data class WidgetRatesSnapshot(
    val bcvUsd: BigDecimal? = null,
    val bcvEur: BigDecimal? = null,
    val usdt: BigDecimal? = null,
    val updatedDate: LocalDate? = null,
) {
    fun vesPerUnit(currency: WidgetCurrency): BigDecimal? = when (currency) {
        WidgetCurrency.VES -> BigDecimal.ONE
        WidgetCurrency.USD -> bcvUsd?.takeIf { it > BigDecimal.ZERO }
        WidgetCurrency.EUR -> bcvEur?.takeIf { it > BigDecimal.ZERO }
        WidgetCurrency.USDT -> usdt?.takeIf { it > BigDecimal.ZERO }
    }

    fun convert(amount: BigDecimal, from: WidgetCurrency, to: WidgetCurrency): BigDecimal? {
        if (from == to) return amount
        val fromVes = vesPerUnit(from) ?: return null
        val toVes = vesPerUnit(to) ?: return null
        if (toVes <= BigDecimal.ZERO) return null
        return (amount * fromVes).divide(toVes, widgetCalcMode)
    }
}

private data class ConvertedOutputRow(
    val currency: WidgetCurrency,
    val formattedValue: String,
    val plainValue: String,
)

/**
 * Minimalist Nothing OS 1-to-3 Currency Converter Widget:
 * - Single flat surface, zero nested cards.
 * - Top: Ndot57 `CONVERSOR` + tiny rate update date (no refresh button).
 * - Left: Active currency + large Ndot57 amount (defaults: `1` for USD/EUR/USDT,
 *   `1 USD BCV` equivalent for VES). Tap opens translucent numeric dialog with
 *   native Android decimal keyboard.
 * - Center: `⇄` flip icon.
 * - Right: All 3 converted values separated by subtle hairlines; tapping any row
 *   promotes it to the left.
 */
class ConverterWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rates = loadLatestWidgetRates()

        provideContent {
            val prefs = currentState<Preferences>()
            val appearance = resolveWidgetAppearance(context, prefs)
            val activeCurrency = WidgetCurrency.fromCode(prefs[CONV_BASE_CURRENCY_KEY])
            val isCustom = prefs[CONV_IS_CUSTOM_KEY] ?: false
            val storedRaw = prefs[CONV_RAW_INPUT_KEY].orEmpty()

            val titleBitmap = renderDotTitleBitmap(
                context = context,
                text = "CONVERSOR",
                textSizeSp = 13f,
                colorOverrideArgb = appearance.dotTitleColorArgb,
            )

            val effectiveRaw = if (isCustom && storedRaw.isNotEmpty()) {
                storedRaw
            } else {
                defaultInputFor(activeCurrency, rates)
            }

            val parsedAmount = runCatching {
                if (effectiveRaw.isBlank() || effectiveRaw == ".") BigDecimal.ZERO else BigDecimal.parseString(effectiveRaw)
            }.getOrDefault(BigDecimal.ZERO)

            val otherCurrencies = WidgetCurrency.entries.filter { it != activeCurrency }
            val outputs = otherCurrencies.map { target ->
                val converted = rates.convert(parsedAmount, activeCurrency, target)
                ConvertedOutputRow(
                    currency = target,
                    formattedValue = converted?.formatWidgetMoney() ?: "--.--",
                    plainValue = converted?.formatPlainInput() ?: "",
                )
            }

            val heroText = "${activeCurrency.symbol} ${formatDisplayInput(effectiveRaw)}"
            val heroSizeSp = when {
                heroText.length <= 5 -> 36f
                heroText.length <= 8 -> 28f
                heroText.length <= 11 -> 22f
                else -> 17f
            }
            val heroBitmap = renderDotTitleBitmap(
                context = context,
                text = heroText,
                textSizeSp = heroSizeSp,
                colorOverrideArgb = appearance.dotTitleColorArgb,
            )

            val dateCaption = rates.updatedDate?.let(::formatTechnicalDate) ?: "--.--.--"
            val editIntent = Intent(context, ConverterAmountDialogActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
                putExtra(ConverterAmountDialogActivity.EXTRA_CURRENCY_CODE, activeCurrency.code)
                putExtra(ConverterAmountDialogActivity.EXTRA_INITIAL_AMOUNT, effectiveRaw)
                putExtra(ConverterAmountDialogActivity.EXTRA_BG_PRESET_ID, appearance.preset.id)
                putExtra(ConverterAmountDialogActivity.EXTRA_OPACITY_PERCENT, appearance.opacityPercent)
            }

            ConverterFlatContent(
                appearance = appearance,
                titleBitmap = titleBitmap,
                dateCaption = dateCaption,
                activeCurrency = activeCurrency,
                heroBitmap = heroBitmap,
                outputs = outputs,
                primarySwapTarget = otherCurrencies.first(),
                primarySwapValue = outputs.first().plainValue,
                editIntent = editIntent,
            )
        }
    }

    private suspend fun loadLatestWidgetRates(): WidgetRatesSnapshot = runCatching {
        val repo = GlobalContext.get().get<ExchangeRateQuoteRepository>()
        val quotes = repo.getAllQuotes().first()
        val bcv = quotes.filter { it.sourceId == "default-bcv" }.maxByOrNull { it.effectiveDate }
        val eur = quotes.filter { it.sourceId == "default-eur-bcv" }.maxByOrNull { it.effectiveDate }
        val usdt = quotes.filter { it.sourceId == "default-binance-usdt" }.maxByOrNull { it.effectiveDate }
            ?: quotes.filter { it.sourceId == "default-paralelo" }.maxByOrNull { it.effectiveDate }
        val latestDate = listOfNotNull(bcv?.effectiveDate, eur?.effectiveDate, usdt?.effectiveDate).maxOrNull()

        WidgetRatesSnapshot(
            bcvUsd = bcv?.rate,
            bcvEur = eur?.rate,
            usdt = usdt?.rate,
            updatedDate = latestDate,
        )
    }.getOrDefault(WidgetRatesSnapshot())

    companion object {
        suspend fun applyAmountAcrossWidgets(
            context: Context,
            currencyCode: String,
            rawAmount: String?,
            resetToDefault: Boolean,
        ) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(ConverterWidget::class.java)
            for (glanceId in ids) {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[CONV_BASE_CURRENCY_KEY] = currencyCode
                        if (resetToDefault || rawAmount.isNullOrBlank()) {
                            this[CONV_IS_CUSTOM_KEY] = false
                            this[CONV_RAW_INPUT_KEY] = ""
                        } else {
                            this[CONV_IS_CUSTOM_KEY] = true
                            this[CONV_RAW_INPUT_KEY] = rawAmount
                        }
                    }
                }
                ConverterWidget().update(context, glanceId)
            }
        }

        internal suspend fun readAppearance(
            context: Context,
            appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
        ): Pair<WidgetBgPreset, Int> = runCatching {
            val manager = GlanceAppWidgetManager(context)
            val targetId = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrNull()
            } else {
                manager.getGlanceIds(ConverterWidget::class.java).firstOrNull()
            } ?: return@runCatching WidgetBgPreset.AUTO to DEFAULT_WIDGET_OPACITY_PERCENT
            val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, targetId)
            val preset = WidgetBgPreset.fromId(prefs[WIDGET_BG_PRESET_KEY])
            val opacity = (prefs[WIDGET_OPACITY_KEY] ?: DEFAULT_WIDGET_OPACITY_PERCENT)
                .coerceIn(MIN_WIDGET_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT)
            preset to opacity
        }.getOrDefault(WidgetBgPreset.AUTO to DEFAULT_WIDGET_OPACITY_PERCENT)

        internal suspend fun applyAppearance(
            context: Context,
            appWidgetId: Int,
            preset: WidgetBgPreset,
            opacityPercent: Int,
        ) {
            val manager = GlanceAppWidgetManager(context)
            val clamped = opacityPercent.coerceIn(MIN_WIDGET_OPACITY_PERCENT, MAX_WIDGET_OPACITY_PERCENT)
            val targetIds = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                listOfNotNull(runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrNull())
            } else {
                manager.getGlanceIds(ConverterWidget::class.java)
            }
            for (glanceId in targetIds) {
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[WIDGET_BG_PRESET_KEY] = preset.id
                        this[WIDGET_OPACITY_KEY] = clamped
                    }
                }
                ConverterWidget().update(context, glanceId)
            }
        }
    }
}

@Composable
private fun ConverterFlatContent(
    appearance: ResolvedWidgetAppearance,
    titleBitmap: Bitmap,
    dateCaption: String,
    activeCurrency: WidgetCurrency,
    heroBitmap: Bitmap,
    outputs: List<ConvertedOutputRow>,
    primarySwapTarget: WidgetCurrency,
    primarySwapValue: String,
    editIntent: Intent,
) {
    // Outer Box paints user-configurable background color + opacity; inner Column tiles dot-matrix overlay
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(appearance.bgColorProvider)
            .cornerRadius(28.dp),
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(appearance.dotOverlayRes))
                .cornerRadius(28.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            // Minimal Header: red dot + CONVERSOR on left, tiny technical date on right
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(6.dp)
                        .background(appearance.headerDotColorProvider)
                        .cornerRadius(99.dp),
                ) {}
                Spacer(modifier = GlanceModifier.width(6.dp))
                Image(
                    provider = ImageProvider(titleBitmap),
                    contentDescription = "CONVERSOR",
                    modifier = GlanceModifier.height(15.dp),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = dateCaption,
                    maxLines = 1,
                    modifier = GlanceModifier.clickable(actionRunCallback<RefreshConverterRatesAction>()),
                    style = TextStyle(
                        color = appearance.inkMutedColorProvider,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                    ),
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            // Flat Nothing OS 1-to-3 instrument layout — zero nested cards
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // LEFT: Centered active currency tag + prominent Ndot57 amount
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .clickable(actionStartActivity(editIntent)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = activeCurrency.tag,
                        maxLines = 1,
                        style = TextStyle(
                            color = appearance.inkMutedColorProvider,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Image(
                        provider = ImageProvider(heroBitmap),
                        contentDescription = "Cambiar monto",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxWidth().height(44.dp),
                    )
                }

                // CENTER: Vertical dotted axis + circular hardware swap disc
                Spacer(modifier = GlanceModifier.width(8.dp))
                Column(
                    modifier = GlanceModifier
                        .width(30.dp)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .width(2.dp)
                            .defaultWeight()
                            .background(ImageProvider(appearance.dividerVRes)),
                    ) {}
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Image(
                        provider = ImageProvider(appearance.swapDiscRes),
                        contentDescription = "Intercambiar moneda",
                        modifier = GlanceModifier
                            .size(30.dp)
                            .clickable(
                                actionRunCallback<FlipConverterCurrencyAction>(
                                    actionParametersOf(
                                        TARGET_CODE_PARAM to primarySwapTarget.code,
                                        TARGET_VALUE_PARAM to primarySwapValue,
                                    ),
                                ),
                            ),
                    )
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .width(2.dp)
                            .defaultWeight()
                            .background(ImageProvider(appearance.dividerVRes)),
                    ) {}
                }
                Spacer(modifier = GlanceModifier.width(10.dp))

                // RIGHT: 3 clean converted values separated by Nothing dotted dividers
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    outputs.forEachIndexed { idx, row ->
                        if (idx > 0) {
                            Box(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(ImageProvider(appearance.dividerHRes)),
                            ) {}
                        }
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .defaultWeight()
                                .clickable(
                                    actionRunCallback<PromoteOutputCurrencyAction>(
                                        actionParametersOf(
                                            TARGET_CODE_PARAM to row.currency.code,
                                            TARGET_VALUE_PARAM to row.plainValue,
                                        ),
                                    ),
                                )
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = row.currency.shortTag,
                                maxLines = 1,
                                style = TextStyle(
                                    color = appearance.inkMutedColorProvider,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                            Spacer(modifier = GlanceModifier.defaultWeight())
                            Text(
                                text = "${row.currency.symbol} ${row.formattedValue}",
                                maxLines = 1,
                                style = TextStyle(
                                    color = appearance.inkColorProvider,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

class PromoteOutputCurrencyAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val targetCode = parameters[TARGET_CODE_PARAM] ?: return
        val targetValue = parameters[TARGET_VALUE_PARAM].orEmpty()
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentCode = prefs[CONV_BASE_CURRENCY_KEY] ?: "USD"
            val isCustom = prefs[CONV_IS_CUSTOM_KEY] ?: false
            prefs.toMutablePreferences().apply {
                this[CONV_LAST_SWAP_KEY] = currentCode
                this[CONV_BASE_CURRENCY_KEY] = targetCode
                if (isCustom && targetValue.isNotBlank()) {
                    this[CONV_RAW_INPUT_KEY] = targetValue
                    this[CONV_IS_CUSTOM_KEY] = true
                } else {
                    this[CONV_RAW_INPUT_KEY] = ""
                    this[CONV_IS_CUSTOM_KEY] = false
                }
            }
        }
        ConverterWidget().update(context, glanceId)
    }
}

class FlipConverterCurrencyAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val fallbackCode = parameters[TARGET_CODE_PARAM] ?: "VES"
        val fallbackValue = parameters[TARGET_VALUE_PARAM].orEmpty()
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentCode = prefs[CONV_BASE_CURRENCY_KEY] ?: "USD"
            val lastSwap = prefs[CONV_LAST_SWAP_KEY]
            val targetCode = if (!lastSwap.isNullOrBlank() && lastSwap != currentCode) lastSwap else fallbackCode
            val isCustom = prefs[CONV_IS_CUSTOM_KEY] ?: false
            prefs.toMutablePreferences().apply {
                this[CONV_LAST_SWAP_KEY] = currentCode
                this[CONV_BASE_CURRENCY_KEY] = targetCode
                if (isCustom && targetCode == fallbackCode && fallbackValue.isNotBlank()) {
                    this[CONV_RAW_INPUT_KEY] = fallbackValue
                    this[CONV_IS_CUSTOM_KEY] = true
                } else {
                    this[CONV_RAW_INPUT_KEY] = ""
                    this[CONV_IS_CUSTOM_KEY] = false
                }
            }
        }
        ConverterWidget().update(context, glanceId)
    }
}

class RefreshConverterRatesAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        runCatching {
            GlobalContext.get().get<ExchangeRateSyncManager>().requestImmediateSync()
        }
        BiyuyoWidgetUpdater.updateAllAsync(context)
    }
}

class ConverterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ConverterWidget()
}

private fun defaultInputFor(currency: WidgetCurrency, rates: WidgetRatesSnapshot): String = when (currency) {
    WidgetCurrency.VES -> rates.bcvUsd?.takeIf { it > BigDecimal.ZERO }?.formatPlainInput() ?: "1"
    WidgetCurrency.USD,
    WidgetCurrency.EUR,
    WidgetCurrency.USDT,
    -> "1"
}

private fun formatTechnicalDate(date: LocalDate): String {
    val dd = date.day.toString().padStart(2, '0')
    val mm = date.month.number.toString().padStart(2, '0')
    val yy = (date.year % 100).toString().padStart(2, '0')
    return "$dd.$mm.$yy"
}

private fun formatDisplayInput(raw: String): String {
    if (raw.isBlank()) return "0"
    val parts = raw.split('.', limit = 2)
    val whole = groupThousands(parts[0].ifEmpty { "0" })
    return if (parts.size == 2) "$whole.${parts[1]}" else whole
}

private fun BigDecimal.formatPlainInput(): String {
    val rounded = roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
    val plain = rounded.toPlainString()
    return if ('.' in plain) plain.trimEnd('0').trimEnd('.') else plain
}

private fun BigDecimal.formatWidgetMoney(): String {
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
    return "${groupThousands(whole)}.$frac"
}

private fun groupThousands(digits: String): String {
    val negative = digits.startsWith("-")
    val body = if (negative) digits.drop(1) else digits
    if (body.length <= 3) return digits
    val sb = StringBuilder()
    if (negative) sb.append('-')
    val head = body.length % 3
    if (head != 0) {
        sb.append(body, 0, head)
        sb.append(',')
    }
    var i = head
    while (i < body.length) {
        sb.append(body, i, i + 3)
        if (i + 3 < body.length) sb.append(',')
        i += 3
    }
    return sb.toString()
}
