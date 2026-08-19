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
            // Names in SPANISH, because they are user-facing copy in an app
            // that is Spanish everywhere else. They were English, which nothing
            // noticed for as long as no screen rendered them — the onboarding
            // wizard had quietly grown its own Spanish list rather than use
            // these, which is the duplication this removes.
            //
            // Sentence case, per Spanish convention: the currency's descriptor
            // is not a proper noun.
            put("USD", CurrencyDefinition("USD", "$",  2, "Dólar estadounidense"))
            put("VES", CurrencyDefinition("VES", "Bs.", 2, "Bolívar venezolano"))
            put("EUR", CurrencyDefinition("EUR", "€",  2, "Euro"))
            put("BRL", CurrencyDefinition("BRL", "R$", 2, "Real brasileño"))
            put("GBP",  CurrencyDefinition("GBP",  "£",  2, "Libra esterlina"))
            put("USDT", CurrencyDefinition("USDT", "₮",  2, "Tether"))
            put("JPY",  CurrencyDefinition("JPY",  "¥",  0, "Yen japonés"))
            put("KWD",  CurrencyDefinition("KWD",  "KD", 3, "Dinar kuwaití"))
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
