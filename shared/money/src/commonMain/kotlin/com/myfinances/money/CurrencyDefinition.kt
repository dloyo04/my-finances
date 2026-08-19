package com.myfinances.money

/**
 * Static descriptor for a currency: its ISO-4217 code, display symbol,
 * number of standard decimal places, and human-readable name.
 *
 * The catalog is hardcoded for v1. Currency data does not change at runtime.
 */
data class CurrencyDefinition(
    val code: String,
    val symbol: String,
    val decimalPlaces: Int,
    val displayName: String,
) {
    init {
        require(decimalPlaces >= 0) { "decimalPlaces must be non-negative: $decimalPlaces" }
    }
    companion object {
        // --- Hardcoded catalog (v1) ---

        // Every symbol here is unique, and a test holds that line. A picker built
        // over [all] renders the symbol, so two currencies sharing one would draw
        // two rows the user cannot tell apart. The Argentine Peso was dropped for
        // exactly that reason: it collided with the US Dollar on "$", and nothing
        // in a Venezuela-first, USD-based app was reaching for it.
        private val CATALOG: Map<String, CurrencyDefinition> = buildMap {
            put("USD", CurrencyDefinition("USD", "$",  2, "US Dollar"))
            put("VES", CurrencyDefinition("VES", "Bs.", 2, "Venezuelan Bolívar Soberano"))
            put("EUR", CurrencyDefinition("EUR", "€",  2, "Euro"))
            put("BRL", CurrencyDefinition("BRL", "R$", 2, "Brazilian Real"))
            put("GBP",  CurrencyDefinition("GBP",  "£",  2, "British Pound"))
            put("USDT", CurrencyDefinition("USDT", "₮",  2, "Tether USD"))
            put("JPY",  CurrencyDefinition("JPY",  "¥",  0, "Japanese Yen"))
            put("KWD",  CurrencyDefinition("KWD",  "KD", 3, "Kuwaiti Dinar"))
        }

        /**
         * Looks up a [CurrencyDefinition] by its ISO-4217 [code].
         *
         * @throws IllegalArgumentException if the code is not in the catalog.
         */
        fun forCode(code: String): CurrencyDefinition =
            CATALOG[code]
                ?: throw IllegalArgumentException(
                    "Unknown currency code: '$code'. Supported: ${CATALOG.keys.sorted()}"
                )

        /** Checks whether the ISO-4217 [code] is supported in the catalog. */
        fun isValid(code: String): Boolean = CATALOG.containsKey(code)

        /** All supported currencies, in catalog insertion order. */
        val all: List<CurrencyDefinition> get() = CATALOG.values.toList()
    }
}
