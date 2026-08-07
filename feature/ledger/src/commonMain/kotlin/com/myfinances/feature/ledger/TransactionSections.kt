package com.myfinances.feature.ledger

import com.myfinances.reporting.domain.TransactionListItem
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

/** Spanish month names, indexed by [LocalDate.monthNumber] - 1. Local to this bucketing rule — no second consumer yet. */
private val monthNames = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
)

/**
 * Buckets [date] against [today]: "Hoy", "Ayer", or an explicit Spanish date — day + month for
 * the current year, day + month + year once the entry crosses a year boundary (design R5/C1).
 */
internal fun dateBucketLabel(date: LocalDate, today: LocalDate): String {
    val yesterday = today.minus(DatePeriod(days = 1))
    return when (date) {
        today -> "Hoy"
        yesterday -> "Ayer"
        else -> {
            val month = monthNames[date.monthNumber - 1]
            if (date.year == today.year) {
                "${date.dayOfMonth} de $month"
            } else {
                "${date.dayOfMonth} de $month de ${date.year}"
            }
        }
    }
}

/**
 * Partitions an already newest-first [items] list into [TransactionSection]s keyed by calendar
 * date in [timeZone]. Preserves both orderings for free: sections appear in the order their first
 * item was encountered (newest date first, since [items] is already sorted that way by
 * [com.myfinances.reporting.domain.TransactionsListService]), and each section's items keep their
 * relative newest-first order too.
 */
internal fun groupIntoSections(
    items: List<TransactionListItem>,
    timeZone: TimeZone,
    today: LocalDate,
): List<TransactionSection> {
    val grouped = LinkedHashMap<LocalDate, MutableList<TransactionListItem>>()
    for (item in items) {
        val date = item.occurredAt.toLocalDateTime(timeZone).date
        grouped.getOrPut(date) { mutableListOf() }.add(item)
    }

    return grouped.map { (date, sectionItems) ->
        TransactionSection(label = dateBucketLabel(date, today), items = sectionItems)
    }
}
