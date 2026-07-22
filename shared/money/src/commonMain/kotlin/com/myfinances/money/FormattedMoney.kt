package com.myfinances.money

/**
 * Sign glyph for a formatted money value, derived solely from the amount's sign.
 * [NEGATIVE] uses U+2212 (MINUS SIGN), never the ASCII hyphen. The escape literal
 * below is the single source of truth so no call site can mistype the glyph, and
 * so the source itself cannot be confused with a hyphen the way a raw glyph would.
 */
enum class MoneySign(val glyph: String) {
    POSITIVE("+"),
    NEGATIVE("\u2212"),
    NONE(""),
}

/**
 * Presentation-ready parts of a [Money] value: sign, currency symbol, and the
 * grouped, currency-scaled amount string. Callers compose these parts as needed
 * (e.g. `sign.glyph + symbol + amount`) -- this type never glues them together.
 */
data class FormattedMoney(
    val sign: MoneySign,
    val symbol: String,
    val amount: String,
)
