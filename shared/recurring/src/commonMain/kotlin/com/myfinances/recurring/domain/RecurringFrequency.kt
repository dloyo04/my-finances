package com.myfinances.recurring.domain

/**
 * How often a [RecurringTemplate] recurs.
 *
 * [RecurringScheduleService] maps each value to a concrete date-advance rule; month-based
 * frequencies ([MONTHLY], [QUARTERLY], [SEMIANNUAL], [ANNUAL]) are end-of-month safe (a
 * template dated the 31st rolls to the last day of a shorter target month).
 */
enum class RecurringFrequency {
    DAILY,
    WEEKLY,
    BIWEEKLY,
    MONTHLY,
    QUARTERLY,
    SEMIANNUAL,
    ANNUAL,
}
