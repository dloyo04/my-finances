package com.nomoney.android.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.designsystem.NoMoneyTheme

/** Height of the top math operator row (`÷ × − +`). */
internal val sharedCalcOperatorKeyHeight = 38.dp

/** Height of each numeric keypad row (`1-2-3`, etc.). */
internal val sharedCalcKeyHeight = 46.dp

internal val sharedCalcMode = DecimalMode(
    decimalPrecision = 12,
    roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
)

@Composable
internal fun NothingCalculatorKeypad(
    palette: OpaqueWidgetDialogPalette,
    digitBg: Color,
    utilityBg: Color,
    onKey: (String) -> Unit,
) {
    val spacing = NoMoneyTheme.spacing
    val typography = NoMoneyTheme.typography

    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        // Math Operator Row: ÷ × − + (matches ConverterScreen)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            listOf("÷", "×", "-", "+").forEach { op ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(sharedCalcOperatorKeyHeight)
                        .clip(NoMoneyTheme.shapes.pill)
                        .background(utilityBg, NoMoneyTheme.shapes.pill)
                        .clickable { onKey(op) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = if (op == "-") "−" else op,
                        style = typography.bodyStrong.copy(fontSize = 17.sp, color = palette.ink),
                    )
                }
            }
        }

        // Unified 1-2-3 top keypad matching ConverterScreen
        val rows = listOf(
            listOf("1", "2", "3", "C"),
            listOf("4", "5", "6", "del"),
            listOf("7", "8", "9", "="),
            listOf(".", "0", "00"),
        )
        rows.forEachIndexed { rowIdx, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                row.forEach { key ->
                    val isClear = key == "C"
                    val isUtility = isClear || key == "del" || key == "="
                    val keyWeight = if (rowIdx == 3 && key == "00") 2f else 1f
                    Box(
                        modifier = Modifier
                            .weight(keyWeight)
                            .height(sharedCalcKeyHeight)
                            .clip(NoMoneyTheme.shapes.pill)
                            .background(if (isUtility) utilityBg else digitBg, NoMoneyTheme.shapes.pill)
                            .clickable { onKey(key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = if (key == "del") "⌫" else key,
                            style = typography.bodyStrong.copy(
                                fontSize = if (key == "del") 16.sp else 17.sp,
                                color = if (isClear) palette.accent else palette.ink,
                            ),
                        )
                    }
                }
            }
        }
    }
}

internal fun applyCalculatorKey(current: String, key: String): String {
    val operators = setOf('+', '-', '×', '÷')
    return when (key) {
        "C" -> "0"
        "del" -> if (current.length > 1) current.dropLast(1) else "0"
        "=" -> {
            val evaluated = evaluateCalculatorExpression(current) ?: return current
            evaluated.formatPlainCalculatorResult()
        }

        "+", "-", "×", "÷" -> {
            if (current.isEmpty()) return "0"
            if (current.last() in operators) {
                current.dropLast(1) + key
            } else if (current.last() == '.') {
                current.dropLast(1) + key
            } else {
                current + key
            }
        }

        "." -> {
            val lastSegment = current.substringAfterLastAny(operators)
            when {
                '.' in lastSegment -> current
                lastSegment.isEmpty() -> "${current}0."
                else -> "$current."
            }
        }

        "00" -> {
            val lastSegment = current.substringAfterLastAny(operators)
            when {
                current == "0" -> "0"
                lastSegment.isEmpty() -> "${current}0"
                current.length <= 20 -> current + "00"
                else -> current
            }
        }

        else -> {
            when {
                current == "0" -> key
                current.length < 22 -> current + key
                else -> current
            }
        }
    }
}

internal fun String.substringAfterLastAny(delimiters: Set<Char>): String {
    val idx = indexOfLast { it in delimiters }
    return if (idx < 0) this else substring(idx + 1)
}

/**
 * Pure [BigDecimal] left-to-right precedence evaluator (`×`/`÷` before `+`/`-`).
 * Zero Double/Float arithmetic.
 */
internal fun evaluateCalculatorExpression(raw: String): BigDecimal? {
    val cleaned = raw.trim().trimEnd('+', '-', '×', '÷', '.')
    if (cleaned.isEmpty()) return BigDecimal.ZERO

    val numbers = mutableListOf<BigDecimal>()
    val ops = mutableListOf<Char>()
    val token = StringBuilder()

    for (ch in cleaned) {
        if (ch == '+' || ch == '-' || ch == '×' || ch == '÷') {
            if (token.isEmpty()) return null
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
        val next = numbers.getOrNull(i + 1) ?: break
        when (op) {
            '×' -> {
                val prev = reducedNums.removeAt(reducedNums.lastIndex)
                reducedNums.add(prev * next)
            }

            '÷' -> {
                if (next.compareTo(BigDecimal.ZERO) == 0) return null
                val prev = reducedNums.removeAt(reducedNums.lastIndex)
                reducedNums.add(prev.divide(next, sharedCalcMode))
            }

            else -> {
                reducedOps.add(op)
                reducedNums.add(next)
            }
        }
    }

    // Pass 2: + and -
    var acc = reducedNums[0]
    for (i in reducedOps.indices) {
        val next = reducedNums[i + 1]
        acc = if (reducedOps[i] == '+') acc + next else acc - next
    }
    return acc
}

internal fun BigDecimal.formatPlainCalculatorResult(): String {
    val rounded = roundToDigitPositionAfterDecimalPoint(2, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)
    val plain = rounded.toPlainString()
    return if ('.' in plain) plain.trimEnd('0').trimEnd('.') else plain
}
