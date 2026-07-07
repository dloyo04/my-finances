package com.myfinances.money

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory holder for the app's base/consolidation currency.
 *
 * Defaults to USD because the target user is Venezuelan and USD, not ARS, is
 * the currency they consolidate reports in.
 *
 * Not yet persisted across app restarts — a future DataStore-backed
 * implementation can replace this without changing the public API, since
 * [baseCurrency] and [baseCurrencyFlow] stay in sync with each other either way.
 */
class BaseCurrencyConfig(
    initialCurrency: CurrencyCode = CurrencyCode("USD"),
) {
    private val _baseCurrency = MutableStateFlow(initialCurrency)

    val baseCurrencyFlow: StateFlow<CurrencyCode> = _baseCurrency.asStateFlow()

    var baseCurrency: CurrencyCode
        get() = _baseCurrency.value
        set(value) {
            _baseCurrency.value = value
        }
}
