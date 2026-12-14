package com.myfinances.feature.rates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.myfinances.exchange.domain.ExchangeRateQuote
import com.myfinances.exchange.repository.ExchangeRateQuoteRepository
import com.myfinances.exchange.sync.ExchangeRateSyncManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val calcDecimalMode = DecimalMode(decimalPrecision = 10, roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
private val mathOperators = setOf('+', '-', '×', '÷')

class ConverterViewModel(
    private val quoteRepository: ExchangeRateQuoteRepository,
    private val syncManager: ExchangeRateSyncManager,
) : ViewModel() {

    private val _state = MutableStateFlow(ConverterUiState())
    val state: StateFlow<ConverterUiState> = _state.asStateFlow()

    init {
        observeQuotes()
        refreshRates()
    }

    private fun observeQuotes() {
        viewModelScope.launch {
            quoteRepository.getAllQuotes().collect { quotes ->
                val snapshot = extractSnapshot(quotes)
                _state.update { current ->
                    recalculate(current.copy(rates = snapshot))
                }
            }
        }
    }

    fun refreshRates() {
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true, syncError = null) }
            try {
                val result = syncManager.requestImmediateSync()
                _state.update { current ->
                    current.copy(
                        isSyncing = false,
                        syncError = result.exceptionOrNull()?.let { "Sin conexión — usando tasas locales" },
                    )
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                _state.update { it.copy(isSyncing = false, syncError = "No se pudieron actualizar las tasas") }
            }
        }
    }

    fun selectFromCurrency(currency: ConverterField) {
        _state.update { current ->
            val nextTo = if (currency == current.toCurrency) current.fromCurrency else current.toCurrency
            recalculate(current.copy(fromCurrency = currency, toCurrency = nextTo))
        }
    }

    fun selectToCurrency(currency: ConverterField) {
        _state.update { current ->
            val nextFrom = if (currency == current.fromCurrency) current.toCurrency else current.fromCurrency
            recalculate(current.copy(fromCurrency = nextFrom, toCurrency = currency))
        }
    }

    fun swapCurrencies() {
        _state.update { current ->
            recalculate(
                current.copy(
                    fromCurrency = current.toCurrency,
                    toCurrency = current.fromCurrency,
                ),
            )
        }
    }

    fun pressKey(key: String) {
        _state.update { current ->
            val expr = current.expressionText
            val nextExpr = when (key) {
                "C" -> "0"
                "del" -> if (expr.length > 1) expr.dropLast(1) else "0"
                "=" -> {
                    val evaluated = evaluateExpression(expr)
                    evaluated?.toCompactPlain() ?: expr
                }
                "+", "-", "×", "÷" -> {
                    when {
                        expr.isEmpty() -> "0"
                        expr.last() in mathOperators -> expr.dropLast(1) + key
                        expr.last() == '.' -> expr.dropLast(1) + key
                        else -> expr + key
                    }
                }
                "." -> {
                    val currentToken = expr.takeLastWhile { it !in mathOperators }
                    when {
                        '.' in currentToken -> expr
                        currentToken.isEmpty() -> "${expr}0."
                        else -> "$expr."
                    }
                }
                "00" -> {
                    val currentToken = expr.takeLastWhile { it !in mathOperators }
                    when {
                        currentToken == "0" -> expr
                        currentToken.isEmpty() -> "${expr}0"
                        expr.length <= 16 -> expr + "00"
                        else -> expr
                    }
                }
                else -> {
                    val currentToken = expr.takeLastWhile { it !in mathOperators }
                    when {
                        currentToken == "0" -> expr.dropLast(1) + key
                        expr.length < 18 -> expr + key
                        else -> expr
                    }
                }
            }
            recalculate(current.copy(expressionText = nextExpr))
        }
    }

    private fun recalculate(state: ConverterUiState): ConverterUiState {
        val evaluated = evaluateExpression(state.expressionText)
        val unitRate = computeRate(
            from = state.fromCurrency,
            to = state.toCurrency,
            rates = state.rates,
        )
        val output = if (evaluated != null && unitRate != null) {
            (evaluated * unitRate).formatTwoDecimals()
        } else {
            ""
        }
        val vesAmount = when {
            evaluated == null -> null
            state.fromCurrency == ConverterField.VES -> evaluated
            else -> vesPerUnit(state.fromCurrency, state.rates)?.let { evaluated * it }
        }
        val unitRateLabel = unitRate?.let { rate ->
            "1 ${state.fromCurrency.code} = ${state.toCurrency.symbol} ${rate.formatTwoDecimals()}"
        }
        return state.copy(
            evaluatedInputText = evaluated?.toCompactPlain() ?: state.expressionText,
            outputText = output,
            vesEquivalentText = vesAmount?.formatTwoDecimals().orEmpty(),
            unitRateText = unitRateLabel,
        )
    }

    /**
     * Exact [BigDecimal] expression evaluator supporting `+`, `-`, `×`, `÷`
     * with standard operator precedence (multiply/divide before add/subtract).
     */
    private fun evaluateExpression(raw: String): BigDecimal? {
        val cleaned = raw.trimEnd { it in mathOperators || it == '.' }
        if (cleaned.isEmpty()) return BigDecimal.ZERO

        val numbers = mutableListOf<BigDecimal>()
        val ops = mutableListOf<Char>()
        val token = StringBuilder()

        for (ch in cleaned) {
            if (ch in mathOperators && token.isNotEmpty()) {
                val parsed = runCatching { BigDecimal.parseString(token.toString()) }.getOrNull() ?: return null
                numbers += parsed
                ops += ch
                token.clear()
            } else {
                token.append(ch)
            }
        }
        if (token.isNotEmpty()) {
            val parsed = runCatching { BigDecimal.parseString(token.toString()) }.getOrNull() ?: return null
            numbers += parsed
        }
        if (numbers.isEmpty()) return BigDecimal.ZERO

        // Pass 1: × and ÷
        val reducedNums = mutableListOf(numbers[0])
        val reducedOps = mutableListOf<Char>()
        for (i in ops.indices) {
            val op = ops[i]
            val right = numbers.getOrNull(i + 1) ?: break
            when (op) {
                '×' -> {
                    val left = reducedNums.removeAt(reducedNums.lastIndex)
                    reducedNums += left * right
                }
                '÷' -> {
                    val left = reducedNums.removeAt(reducedNums.lastIndex)
                    if (right == BigDecimal.ZERO) return null
                    reducedNums += left.divide(right, calcDecimalMode)
                }
                else -> {
                    reducedOps += op
                    reducedNums += right
                }
            }
        }

        // Pass 2: + and -
        var acc = reducedNums[0]
        for (i in reducedOps.indices) {
            val right = reducedNums.getOrNull(i + 1) ?: break
            acc = when (reducedOps[i]) {
                '+' -> acc + right
                '-' -> acc - right
                else -> acc
            }
        }
        return if (acc < BigDecimal.ZERO) BigDecimal.ZERO else acc
    }

    private fun BigDecimal.toCompactPlain(): String {
        val rounded = roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
        val plain = rounded.toPlainString()
        return if ('.' in plain) plain.trimEnd('0').trimEnd('.') else plain
    }

    private fun computeRate(
        from: ConverterField,
        to: ConverterField,
        rates: LiveRatesSnapshot,
    ): BigDecimal? {
        if (from == to) return BigDecimal.ONE
        val fromVes = vesPerUnit(from, rates) ?: return null
        val toVes = vesPerUnit(to, rates) ?: return null
        if (toVes <= BigDecimal.ZERO) return null
        return fromVes.divide(toVes, calcDecimalMode)
    }

    private fun vesPerUnit(currency: ConverterField, rates: LiveRatesSnapshot): BigDecimal? = when (currency) {
        ConverterField.VES -> BigDecimal.ONE
        ConverterField.USD -> rates.bcvUsd?.takeIf { it > BigDecimal.ZERO }
        ConverterField.EUR -> rates.bcvEur?.takeIf { it > BigDecimal.ZERO }
        ConverterField.USDT -> rates.usdt?.takeIf { it > BigDecimal.ZERO }
    }

    private fun extractSnapshot(quotes: List<ExchangeRateQuote>): LiveRatesSnapshot {
        fun latestFor(sourceId: String): ExchangeRateQuote? =
            quotes.asSequence()
                .filter { it.sourceId == sourceId }
                .maxByOrNull { it.effectiveDate }

        val bcv = latestFor("default-bcv")
        val eur = latestFor("default-eur-bcv")
        val usdt = latestFor("default-binance-usdt") ?: latestFor("default-paralelo")
        val latestDate = listOfNotNull(bcv?.effectiveDate, eur?.effectiveDate, usdt?.effectiveDate)
            .maxOrNull()
            ?.toString()

        return LiveRatesSnapshot(
            bcvUsd = bcv?.rate,
            bcvEur = eur?.rate,
            usdt = usdt?.rate,
            lastDate = latestDate,
        )
    }
}
