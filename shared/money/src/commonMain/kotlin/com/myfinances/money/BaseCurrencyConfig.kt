package com.myfinances.money

/**
 * In-memory holder for the app's base/consolidation currency.
 *
 * Defaults to USD per spec amendment (R-CUR-08 amended: user is Venezuelan,
 * base currency is USD, not ARS).
 *
 * Persistence is wired in T-040 (DataStore). For now this is a simple
 * mutable holder suitable for testing and onboarding flow in-memory.
 */
class BaseCurrencyConfig(
    initialCurrency: CurrencyCode = CurrencyCode("USD"),
) {
    var baseCurrency: CurrencyCode = initialCurrency
}
