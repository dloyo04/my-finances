package com.nomoney.android.notifications

import com.nomoney.android.share.ParsedSharedReceipt
import com.nomoney.android.share.SharedReceiptParser

object BankNotificationParser {
    private val marketAlert = Regex(
        """(?i)\b(?:precio\s+(?:actual|de\s+mercado)|alerta\s+de\s+precio|cotizaci[oó]n|price\s+alert|(?:current|market)\s+price|(?:price|precio)\s+(?:has\s+)?(?:reached|risen|fallen|subido|bajado|alcanzado))\b""",
    )
    // Deliberately limited synthetic grammar; real OKX notification formats are not verified.
    private val okxCompleted = Regex(
        """(?i)^(?:OKX\s*[:\-]\s*)?(received|sent|recibiste|enviaste)\s+([0-9]+(?:[.,][0-9]{1,2})?)\s+(USDT|USD|EUR|VES)$""",
    )

    fun parse(text: String, source: String? = null): ParsedSharedReceipt? {
        if (source == "OKX") {
            val match = okxCompleted.matchEntire(text.trim()) ?: return null
            val amount = match.groupValues[2].replace(',', '.')
            if (amount.none { it in '1'..'9' }) return null
            val mode = if (match.groupValues[1].lowercase() in setOf("received", "recibiste")) "INCOME" else "EXPENSE"
            return ParsedSharedReceipt(mode, amount, match.groupValues[3].uppercase(), "OKX", "OKX")
        }
        // The shared parser cannot associate an amount with transaction language rather than a market price.
        if (marketAlert.containsMatchIn(text)) return null
        return SharedReceiptParser.parse(text)
    }
}
