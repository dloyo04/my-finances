package com.nomoney.reporting.domain

import com.nomoney.money.Money
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Pending only: booked movements already contribute to the opening balance. */
data class ScheduledCashFlow(val due: LocalDate, val delta: Money, val reserveId: String? = null)

data class BalanceForecast(val balances: Map<Int, Money>, val availableToday: Money)

/**
 * One profile and currency per call. Reserves are funded, non-overlapping amounts.
 * A payment consumes its own earmark before it reduces free cash. Same-day debits
 * precede credits because a scheduled deposit has no guaranteed settlement time.
 */
fun forecastBalance(
    today: LocalDate,
    opening: Money,
    pending: List<ScheduledCashFlow>,
    reserves: Map<String, Money> = emptyMap(),
): BalanceForecast {
    val zero = Money.zero(opening.currency)
    require(reserves.all { (id, amount) -> id.isNotBlank() && amount.currency == opening.currency && amount >= zero }) {
        "Reserves need an identifier and a non-negative amount in the opening currency"
    }
    val remaining = reserves.toMutableMap()
    var reserved = reserves.values.fold(zero, Money::plus)
    var balance = opening
    var minimum = opening - reserved
    val horizon = today + DatePeriod(days = 30)
    val flows = pending.filter { it.due <= horizon }
    require(flows.all { it.delta.currency == opening.currency }) { "Convert scheduled amounts before forecasting" }
    val ordered = flows.sortedWith(compareBy({ it.due }, { it.delta }))
    var next = 0
    val balances = listOf(7, 15, 30).associateWith { days ->
        val through = today + DatePeriod(days = days)
        while (next < ordered.size && ordered[next].due <= through) {
            val flow = ordered[next++]
            balance += flow.delta
            val id = flow.reserveId
            if (id != null && flow.delta < zero) {
                val held = remaining[id] ?: zero
                val used = minOf(held, zero - flow.delta)
                remaining[id] = held - used
                reserved -= used
            }
            minimum = minOf(minimum, balance - reserved)
        }
        balance
    }
    return BalanceForecast(balances, maxOf(zero, minimum))
}
