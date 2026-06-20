package com.myfinances.money

/**
 * Thrown when arithmetic is attempted between two [Money] values
 * that have different [CurrencyCode]s.
 *
 * Mixing currencies in addition or subtraction is a domain error —
 * the caller must explicitly convert first.
 */
class CurrencyMismatchException(
    expected: CurrencyCode,
    actual: CurrencyCode,
) : IllegalArgumentException(
    "Currency mismatch: expected ${expected.value} but got ${actual.value}"
)
