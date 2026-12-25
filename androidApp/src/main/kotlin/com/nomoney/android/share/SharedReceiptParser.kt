package com.nomoney.android.share

/**
 * Result of parsing a shared bank/Pago Móvil/WhatsApp receipt text via Android `ACTION_SEND`.
 */
data class ParsedSharedReceipt(
    val mode: String,
    val amount: String,
    val currency: String,
    val bankHint: String? = null,
    val note: String? = null,
)

/**
 * Deterministic, offline parser for Venezuelan & international payment receipts
 * shared from banking apps, SMS, or WhatsApp (BDV, Banesco, Mercantil, BVC,
 * Provincial, BNC, Tesoro, Binance, Zelle, Cashea, Krece).
 */
object SharedReceiptParser {

    private val currencyAmountRegex = Regex(
        """(?i)(Bs\.?[SD]?|VES|USDT|USD|EUR|US\$|\$|€)\s*[:=]?\s*([0-9]{1,3}(?:[.,][0-9]{3})*(?:[.,][0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)""",
    )

    private val trailingCurrencyAmountRegex = Regex(
        """(?i)([0-9]{1,3}(?:[.,][0-9]{3})*(?:[.,][0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)\s*(Bs\.?[SD]?|VES|USDT|USD|EUR|\$|€)""",
    )

    private val labeledAmountRegex = Regex(
        """(?i)(?:monto|importe|total|valor|pagaste|pagó|recibiste|transferiste|enviaste|abonado)\s*[:=]?\s*(?:Bs\.?[SD]?|VES|USDT|USD|EUR|US\$|\$|€)?\s*([0-9]{1,3}(?:[.,][0-9]{3})*(?:[.,][0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)""",
    )

    private val referenceRegex = Regex(
        """(?i)(?:ref(?:erencia)?|operaci[oó]n|comprobante|nro\.?)\s*[:#.]?\s*([A-Z0-9-]{4,18})""",
    )

    private val incomeKeywords = listOf(
        "recibiste",
        "has recibido",
        "te pagó",
        "te pago",
        "te envió",
        "te envio",
        "abono",
        "acreditado",
        "crédito",
        "credito",
        "ingreso",
        "depósito",
        "deposito",
    )

    private val bankPatterns: List<Pair<String, Regex>> = listOf(
        "Banco de Venezuela" to Regex("""(?i)\b(bdv|banco de venezuela|venezuela)\b"""),
        "Banesco" to Regex("""(?i)\bbanesco\b"""),
        "Mercantil" to Regex("""(?i)\bmercantil\b"""),
        "BVC" to Regex("""(?i)\b(bvc|venezolano de cr[eé]dito)\b"""),
        "Provincial" to Regex("""(?i)\b(bbva|provincial)\b"""),
        "BNC" to Regex("""(?i)\b(bnc|nacional de cr[eé]dito)\b"""),
        "Bancamiga" to Regex("""(?i)\bbancamiga\b"""),
        "Tesoro" to Regex("""(?i)\btesoro\b"""),
        "Binance" to Regex("""(?i)\b(binance|usdt|p2p)\b"""),
        "Zelle" to Regex("""(?i)\bzelle\b"""),
        "Cashea" to Regex("""(?i)\bcashea\b"""),
        "Krece" to Regex("""(?i)\bkrece\b"""),
    )

    fun parse(rawText: String): ParsedSharedReceipt? {
        val text = rawText.trim()
        if (text.isEmpty()) return null

        val leadingMatch = currencyAmountRegex.find(text)
        val trailingMatch = if (leadingMatch == null) trailingCurrencyAmountRegex.find(text) else null
        val labeledMatch = if (leadingMatch == null && trailingMatch == null) labeledAmountRegex.find(text) else null

        val rawCurrencyToken: String?
        val rawNumber: String?
        when {
            leadingMatch != null -> {
                rawCurrencyToken = leadingMatch.groupValues[1]
                rawNumber = leadingMatch.groupValues[2]
            }
            trailingMatch != null -> {
                rawNumber = trailingMatch.groupValues[1]
                rawCurrencyToken = trailingMatch.groupValues[2]
            }
            labeledMatch != null -> {
                rawNumber = labeledMatch.groupValues[1]
                rawCurrencyToken = null
            }
            else -> return null
        }

        val normalizedAmount = normalizeAmount(rawNumber) ?: return null
        val currency = resolveCurrency(rawCurrencyToken, text)
        val lower = text.lowercase()
        val isIncome = incomeKeywords.any { lower.contains(it) }
        val bankHint = bankPatterns.firstOrNull { (_, regex) -> regex.containsMatchIn(text) }?.first
        val ref = referenceRegex.find(text)?.groupValues?.getOrNull(1)
        val isPagoMovil = lower.contains("pago móvil") || lower.contains("pago movil") || lower.contains("p2c")

        val noteParts = buildList {
            if (isPagoMovil) add("Pago Móvil")
            if (bankHint != null) add(bankHint)
            if (ref != null) add("Ref $ref")
        }
        val note = if (noteParts.isNotEmpty()) {
            noteParts.joinToString(" · ")
        } else {
            text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(60)
        }

        return ParsedSharedReceipt(
            mode = if (isIncome) "INCOME" else "EXPENSE",
            amount = normalizedAmount,
            currency = currency,
            bankHint = bankHint,
            note = note,
        )
    }

    private fun resolveCurrency(token: String?, fullText: String): String {
        val t = token?.trim()?.lowercase().orEmpty()
        val lower = fullText.lowercase()
        return when {
            t == "usdt" -> "USDT"
            t.startsWith("bs") || t == "ves" -> "VES"
            t == "eur" || t == "€" -> "EUR"
            t == "usd" || t == "$" || t == "us$" -> "USD"
            lower.contains("usdt") || lower.contains("binance") -> "USDT"
            lower.contains("bs.") || lower.contains("ves") || lower.contains("bolívares") || lower.contains("bolivares") || lower.contains("pago móvil") || lower.contains("pago movil") -> "VES"
            lower.contains("eur") || lower.contains("€") -> "EUR"
            else -> "USD"
        }
    }

    /**
     * Normalizes both Venezuelan (`1.250,50`) and US (`1,250.50`) numeric formats
     * into a plain dot-decimal string (`1250.50`).
     */
    internal fun normalizeAmount(raw: String): String? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null

        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')

        val normalized = when {
            lastComma >= 0 && lastDot >= 0 -> {
                if (lastComma > lastDot) {
                    // Venezuelan/European: 1.250,50
                    cleaned.replace(".", "").replace(',', '.')
                } else {
                    // US: 1,250.50
                    cleaned.replace(",", "")
                }
            }
            lastComma >= 0 -> {
                val digitsAfter = cleaned.length - lastComma - 1
                if (digitsAfter in 1..2) {
                    cleaned.replace(',', '.')
                } else {
                    cleaned.replace(",", "")
                }
            }
            lastDot >= 0 -> {
                val digitsAfter = cleaned.length - lastDot - 1
                if (digitsAfter in 1..2) {
                    cleaned
                } else {
                    cleaned.replace(".", "")
                }
            }
            else -> cleaned
        }

        val valid = normalized.toDoubleOrNull() ?: return null
        if (valid <= 0.0) return null
        return normalized
    }
}
