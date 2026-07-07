package com.myfinances.money

/**
 * ISO-4217 currency code (e.g. "USD", "VES", "EUR").
 *
 * Implemented as an inline value class so it has zero runtime overhead
 * while providing compile-time type safety over a raw String.
 */
@JvmInline
value class CurrencyCode(val value: String) {
    init {
        require(value.isNotBlank()) { "CurrencyCode must not be blank" }
        require(value == value.uppercase()) { "CurrencyCode must be uppercase: $value" }
    }

    override fun toString(): String = value
}
