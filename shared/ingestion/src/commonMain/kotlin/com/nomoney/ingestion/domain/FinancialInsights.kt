package com.nomoney.ingestion.domain

import com.nomoney.money.Money
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Positive expenses only, prepared from confirmed ledger postings by the caller. */
data class ExpenseFact(val profileId: String, val date: LocalDate, val merchant: String, val amount: Money) {
    init { require(profileId.isNotBlank() && amount.amount > BigDecimal.ZERO) }
}
data class MonthlyExpenseChange(val current: Money, val previous: Money)
data class RecurringCandidate(val merchant: String, val amount: Money, val dates: List<LocalDate>)

/** Exact aggregates suitable for a UI or for a future language model to explain. */
object FinancialInsights {
    fun monthlyChanges(facts: List<ExpenseFact>, profileId: String, today: LocalDate): List<MonthlyExpenseChange> {
        val currentMonth = monthIndex(today)
        val relevant = facts.filter { it.profileId == profileId && it.date <= today && monthIndex(it.date) in currentMonth - 1..currentMonth }
        return relevant.groupBy { it.amount.currency }.map { (currency, entries) ->
            fun sum(month: Int): Money = entries.filter { monthIndex(it.date) == month }
                .fold(Money.zero(currency)) { total, fact -> total + fact.amount }
            MonthlyExpenseChange(sum(currentMonth), sum(currentMonth - 1))
        }.sortedBy { it.current.currency.value }
    }

    /** Only a candidate: exact merchant, currency and amount on three roughly monthly dates. */
    fun possibleMonthlyRecurring(facts: List<ExpenseFact>, profileId: String): List<RecurringCandidate> =
        facts.filter { it.profileId == profileId && it.merchant.isNotBlank() }
            .groupBy { Triple(it.merchant.trim().lowercase(), it.amount.currency, it.amount.amount.toStringExpanded().let { decimal -> if ('.' in decimal) decimal.trimEnd('0').trimEnd('.') else decimal }) }
            .values.mapNotNull { group ->
                val sorted = group.sortedBy { it.date }
                val dates = sorted.map { it.date }.distinct()
                val recent = dates.takeLast(3)
                if (recent.size < 3 || recent.zipWithNext().any { (a, b) -> a.daysUntil(b) !in 25..35 }) null
                else RecurringCandidate(sorted.last().merchant, sorted.last().amount, recent)
            }

    private fun monthIndex(date: LocalDate): Int = date.year * 12 + date.month.ordinal
}
