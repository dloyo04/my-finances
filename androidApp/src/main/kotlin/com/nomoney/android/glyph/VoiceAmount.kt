package com.nomoney.android.glyph

private val units = listOf(
    "cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve",
    "diez", "once", "doce", "trece", "catorce", "quince", "dieciseis", "diecisiete", "dieciocho", "diecinueve",
)
private val tens = listOf("veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa")
private val amounts = buildMap {
    units.forEachIndexed { index, word -> put(word, index) }
    put("un", 1)
    tens.forEachIndexed { index, word ->
        val base = (index + 2) * 10
        put(word, base)
        for (digit in 1..9) {
            val suffix = if (digit == 1) "un" else units[digit]
            put(if (base == 20) "veinti$suffix" else "$word y $suffix", base + digit)
        }
    }
}
private val numberWords = Regex("""\b(?:${amounts.keys.joinToString("|")}|cien|ciento|\w+cientos|mil|millon|millones)\b""")
private val spoken = Regex(
    """^(gaste|pague|compre|costo|recibi|cobre|me pagaron|ingrese) (.+?) (dolares|dolar|euros?|bolivares|bolivar|usd|usdt|ves|eur|bs|tether)\b(.*)$""",
)

/** Reject mixed corrections before a model or digit parser can pick just one of the amounts. */
internal fun normalizeVoiceAmount(text: String): String? {
    if (text.length > 500) return null
    val clean = text.lowercase().trim().replace(Regex("""\s+"""), " ")
        .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u')
    val evidence = clean.replace(Regex("""\b(en|por|para) un (?!(?:dolar|euro|bolivar|usd|usdt|eur|ves)\b)"""), " ")
    if (!numberWords.containsMatchIn(evidence)) return text
    val match = spoken.matchEntire(clean) ?: return null
    val value = amounts[match.groupValues[2]] ?: return null
    val rest = match.groupValues[4]
    if (value == 0 || numberWords.containsMatchIn(rest.replace(Regex("""\b(en|por|para) un """), " ")) || rest.any(Char::isDigit)) return null
    return clean.replaceRange(requireNotNull(match.groups[2]).range, value.toString())
}
