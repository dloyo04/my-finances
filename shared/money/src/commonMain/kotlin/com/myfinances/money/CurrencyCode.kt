package com.myfinances.money

// Imported explicitly rather than relying on the implicit `kotlin.jvm.*` that
// Android/JVM source sets get for free — Native does not, so without this the
// annotation resolves on Android and fails to resolve everywhere else. It is an
// optional expectation in common code: a no-op on targets that have no JVM
// inline classes, and still the real thing on Android.
import kotlin.jvm.JvmInline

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
