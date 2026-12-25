package com.nomoney.android.glyph

import com.nomoney.android.notifications.PendingBankDraft
import com.nomoney.android.share.SharedReceiptParser
import java.util.UUID

/**
 * Parses natural spoken Spanish phrases captured via the Nothing Glyph Button
 * hold-to-record interaction into a 1-tap [PendingBankDraft].
 *
 * Examples:
 * - "gasté 12 dólares en café por Mercantil"
 * - "pagué 450 bolívares en comida con BDV"
 * - "recibí 50 usdt en Binance"
 */
object VoiceExpenseParser {

    private val incomeRegex = Regex(
        """\b(recib[ií]|me pagaron|ingres[eéo]|cobr[eé]|abono|gan[eé]|dep[oó]sito)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val transferRegex = Regex(
        """\b(transfer[ií]|pas[eé]|mov[ií])\b""",
        RegexOption.IGNORE_CASE,
    )
    private val numberRegex = Regex("""\b(\d+(?:[.,]\d{1,2})?)\b""")
    private val conceptRegex = Regex(
        """\b(?:en|de|para)\s+([a-záéíóúñ0-9 ]{2,28})""",
        RegexOption.IGNORE_CASE,
    )

    fun parseToDraft(spokenText: String): PendingBankDraft? {
        val cleaned = spokenText.trim()
        if (cleaned.isBlank()) return null

        // 1. Try SharedReceiptParser first (handles banks, currency symbols, Venezuelan amounts)
        val receipt = SharedReceiptParser.parse(cleaned)

        val lower = cleaned.lowercase()
        val amount = receipt?.amount
            ?: numberRegex.find(cleaned)?.groupValues?.get(1)?.replace(',', '.')
            ?: return null

        val currency = when {
            lower.contains("usdt") || lower.contains("tether") || lower.contains("binance") -> "USDT"
            lower.contains("euro") || lower.contains("eur") || lower.contains("€") -> "EUR"
            lower.contains("bolivar") || lower.contains("bolívar") || lower.contains("bs") || lower.contains("ves") -> "VES"
            lower.contains("dolar") || lower.contains("dólar") || lower.contains("usd") || lower.contains("$") -> "USD"
            receipt != null -> receipt.currency
            else -> "USD"
        }

        val mode = when {
            incomeRegex.containsMatchIn(cleaned) -> "INCOME"
            transferRegex.containsMatchIn(cleaned) -> "TRANSFER"
            receipt != null -> receipt.mode
            else -> "EXPENSE"
        }

        val bank = receipt?.bankHint ?: detectSpokenBank(lower) ?: "Voz"
        val concept = conceptRegex.find(cleaned)?.groupValues?.get(1)
            ?.replace(Regex("""\b(por|con|en|desde)\s+(bdv|mercantil|tesoro|bancamiga|bvc|binance|venezuela).*""", RegexOption.IGNORE_CASE), "")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        val note = concept ?: cleaned.take(48)

        return PendingBankDraft(
            id = UUID.randomUUID().toString(),
            bankName = bank,
            mode = mode,
            amount = amount,
            currency = currency,
            note = note,
            receivedAtEpochMs = System.currentTimeMillis(),
        )
    }

    private fun detectSpokenBank(lower: String): String? = when {
        lower.contains("venezuela") || lower.contains("bdv") -> "Banco de Venezuela"
        lower.contains("mercantil") -> "Mercantil"
        lower.contains("tesoro") -> "Tesoro"
        lower.contains("bancamiga") -> "Bancamiga"
        lower.contains("bvc") || lower.contains("venezolano") -> "BVC"
        lower.contains("binance") -> "Binance"
        else -> null
    }
}
