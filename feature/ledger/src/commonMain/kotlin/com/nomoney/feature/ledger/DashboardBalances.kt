package com.nomoney.feature.ledger

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.nomoney.ledger.domain.EntryType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import com.nomoney.money.MoneyDisplayFormatter
import com.nomoney.reporting.domain.AccountBalance
import com.nomoney.reporting.domain.RecentEntry
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

private val consolidationDecimalMode = DecimalMode(
    decimalPrecision = 12,
    roundingMode = RoundingMode.ROUND_HALF_AWAY_FROM_ZERO,
)

internal data class BalanceTrendPoint(
    val date: LocalDate,
    val balance: BigDecimal,
    val level: Int,
)

internal data class NativeBalanceBucket(
    val title: String,
    val code: String,
    val accountCount: Int,
    val amountText: String,
    val equivalentText: String?,
)

internal fun buildBalanceCards(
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
        val equivalent = if (code.value == "VES" && bcvUsdRate != null && bcvUsdRate > BigDecimal.ZERO) {
            val usdEq = total.divide(bcvUsdRate, consolidationDecimalMode)
            "≈ ${MoneyDisplayFormatter.compact(Money(usdEq, CurrencyCode("USD")))} BCV"
        } else {
            null
        }
        result += NativeBalanceBucket(
            title = title,
            code = shortCode,
            accountCount = matching.size,
            amountText = MoneyDisplayFormatter.compact(Money(total, code)),
            equivalentText = equivalent,
        )
    }
    return result
}

internal fun computeBalanceEvolution14Days(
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

internal fun formatShortDayMonth(date: LocalDate): String {
    val months = listOf("ENE", "FEB", "MAR", "ABR", "MAY", "JUN", "JUL", "AGO", "SEP", "OCT", "NOV", "DIC")
    val m = months.getOrElse(date.month.ordinal) { "" }
    return "${date.day} $m"
}

internal fun computeConsolidatedBalance(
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
