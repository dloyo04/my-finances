package com.nomoney.reporting.domain

import com.nomoney.money.CurrencyCode
import kotlinx.datetime.LocalDate

/**
 * Loads a 7/15/30-day [BalanceForecast] for [currency] as of [today].
 * Implemented in the composition root so `:shared:reporting` stays decoupled
 * from `:shared:recurring`, `:shared:budgets`, and `:shared:goals`.
 */
fun interface BalanceForecastLoader {
    suspend operator fun invoke(currency: CurrencyCode, today: LocalDate): BalanceForecast?
}

/**
 * Counts unconfirmed recurring subscription candidates for the active profile.
 */
fun interface SubscriptionCountLoader {
    suspend fun count(): Int
}
