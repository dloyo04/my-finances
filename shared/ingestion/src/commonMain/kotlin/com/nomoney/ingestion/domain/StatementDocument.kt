package com.nomoney.ingestion.domain

import com.nomoney.money.CurrencyDefinition
import kotlinx.datetime.LocalDate

/** A visible text fragment in page coordinates, independent of the OCR implementation. */
data class DocumentWord(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
    init { require(right > left && bottom > top) }
    val centerX: Int get() = left + (right - left) / 2
    val centerY: Int get() = top + (bottom - top) / 2
}

/** Converts supported visual layouts into the existing statement review contract.
 * It abstains on ambiguous movement signs, date or decimal formats instead of guessing.
 */
object StatementDocument {
    private val datePrefix = Regex("""^(\d{4}-\d{1,2}-\d{1,2}|\d{1,2}[/.-]\d{1,2}[/.-]\d{4})(?=\s|$)""")
    private val dateLike = Regex("""^\S{1,4}[/.-]\S{1,2}[/.-]\S{2,4}(?=\s|$)""")
    private val reference = Regex("""\b(?:ref\.?|referencia)\s*[:#]\s*([\w-]{1,128})\b""", RegexOption.IGNORE_CASE)
    private val summary = Regex("""^(?:saldo(?: inicial| final| anterior| disponible)?|total(?:es| debitos| creditos| cargos| abonos)?|balance(?: forward| brought forward)?|opening balance|closing balance)(?:\s|:|$)""")
    private val signedAmount = Regex("""(?:^|\s)([+-]|debito|cargo|credito|abono|debit|credit)\s*([0-9][0-9.,]*)$""")
    private val trailingKind = Regex("""(?:^|\s)([0-9][0-9.,]*)\s+(debito|cargo|credito|abono|debit|credit|dr|cr)$""")
    private val signedWithoutDate = Regex("""(?:^|\s)[+-]\s*\d""")
    private val decimalToken = Regex("""(?:^|\s)\d+[.,]\d+(?:\s|$)""")
    private val currencyTokens = Regex(
        """(?<![\p{L}\d])(?:${CurrencyDefinition.all.joinToString("|") { Regex.escape(it.code) }}|US\$|R\$|Bs\.?|€|£|¥|₮|\$)(?![\p{L}])""",
        RegexOption.IGNORE_CASE,
    )

    fun parse(pages: List<List<DocumentWord>>, confirmedCurrency: String): StatementPreview {
        require(CurrencyDefinition.isValid(confirmedCurrency)) { "Moneda no admitida" }
        require(pages.size <= 20 && pages.sumOf { it.size } <= 30_000 &&
            pages.sumOf { page -> page.sumOf { it.text.length } } <= 1_000_000) { "Documento demasiado grande" }
        val accepted = mutableListOf<StatementRow>()
        val errors = mutableListOf<StatementError>()
        var rowNumber = 0
        pages.forEach { page ->
            var table: Table? = null
            groupRows(page).forEach rowLoop@ { words ->
                rowNumber++
                val raw = words.joinToString(" ") { it.text }.replace('−', '-').replace('–', '-').trim()
                val layout = tableHeader(words)
                if (layout != null) {
                    table = layout
                    return@rowLoop
                }
                if (Regex("""^(moneda|currency)\s*[:=]""", RegexOption.IGNORE_CASE).containsMatchIn(raw)) {
                    val declared = currencyTokens.findAll(raw).toList()
                    if (declared.isEmpty() || declared.any { currencyCode(it.value, confirmedCurrency) != confirmedCurrency }) {
                        errors += StatementError(rowNumber, "La moneda del documento es desconocida o no coincide con la cuenta")
                    }
                    return@rowLoop
                }
                val dateMatch = datePrefix.find(raw)
                val body = dateMatch?.let { raw.drop(it.range.last + 1).trim() } ?: raw
                val summaryBody = normalize(body.stripCurrencies())
                val summaryLabel = summary.find(summaryBody)
                if (summaryLabel != null && summaryBody.drop(summaryLabel.range.last + 1).all {
                        it.isWhitespace() || it.isDigit() || it in ":+-.,"
                    }) return@rowLoop
                if (dateMatch == null) {
                    if (dateLike.containsMatchIn(raw) || signedWithoutDate.containsMatchIn(raw) ||
                        (table?.potentialMovement(words) == true)) {
                        errors += StatementError(rowNumber, "Fecha ausente o no reconocida")
                    }
                    return@rowLoop
                }
                val date = parseDate(dateMatch.value)
                val conflictingCurrency = currencyTokens.findAll(raw).any { currencyCode(it.value, confirmedCurrency) != confirmedCurrency }
                val row = if (date == null || conflictingCurrency) null
                else table?.let { parseTable(words, it, date, confirmedCurrency, rowNumber) }
                    ?: if (table == null) parseSigned(body, date, confirmedCurrency, rowNumber) else null
                if (row == null) {
                    errors += StatementError(rowNumber, if (conflictingCurrency) "La moneda no coincide con la cuenta"
                        else "Fecha, importe o columnas ambiguos; revisa el documento")
                } else {
                    accepted += row
                }
                require(accepted.size + errors.size <= 500) { "Máximo 500 movimientos por documento" }
            }
            require(accepted.size + errors.size <= 500) { "Máximo 500 movimientos por documento" }
        }
        accepted.filter { it.reference != null }.groupBy { it.reference }.values.filter { it.size > 1 }.forEach { repeats ->
            errors += StatementError(repeats.first().rowNumber, "Referencia repetida en el documento")
        }
        if (accepted.isEmpty() && errors.isEmpty()) errors += StatementError(0, "No se encontraron movimientos reconocibles")
        return StatementPreview(accepted, errors)
    }

    private fun groupRows(words: List<DocumentWord>): List<List<DocumentWord>> {
        val groups = mutableListOf<MutableList<DocumentWord>>()
        words.filter { it.text.isNotBlank() }.sortedWith(compareBy({ it.centerY }, { it.left })).forEach { word ->
            // Compare to the first fragment, not a growing union that could merge adjacent rows.
            val last = groups.lastOrNull()
            val anchor = last?.first()
            if (anchor != null && minOf(word.bottom, anchor.bottom) - maxOf(word.top, anchor.top) >
                minOf(word.bottom - word.top, anchor.bottom - anchor.top) / 2) {
                last += word
            } else groups += mutableListOf(word)
        }
        return groups.map { it.sortedBy { word -> word.left } }
    }

    private enum class Column { DATE, DESCRIPTION, REFERENCE, DEBIT, CREDIT, BALANCE }
    private data class Table(val headers: List<Pair<Column, DocumentWord>>) {
        fun potentialMovement(words: List<DocumentWord>): Boolean {
            val parsed = cells(words)
            return listOf(Column.DEBIT, Column.CREDIT).any { parsed[it]?.any(Char::isDigit) == true }
        }

        fun cells(words: List<DocumentWord>): Map<Column, String> = words.groupBy { word ->
            val index = (0 until headers.lastIndex).firstOrNull { i ->
                word.centerX < (headers[i].second.right + headers[i + 1].second.left) / 2
            } ?: headers.lastIndex
            headers[index].first
        }.mapValues { (_, value) -> value.joinToString(" ") { it.text }.trim() }
    }

    private fun tableHeader(words: List<DocumentWord>): Table? {
        val headers = words.mapNotNull { word ->
            val column = when (normalize(word.text.trim().trimEnd(':'))) {
                "fecha", "date" -> Column.DATE
                "descripcion", "concepto", "detalle", "description", "merchant" -> Column.DESCRIPTION
                "ref", "ref.", "referencia", "reference" -> Column.REFERENCE
                "debito", "debitos", "cargo", "cargos", "debit" -> Column.DEBIT
                "credito", "creditos", "abono", "abonos", "credit" -> Column.CREDIT
                "saldo", "balance" -> Column.BALANCE
                else -> null
            }
            column?.let { it to word }
        }
        val columns = headers.map { it.first }
        if (headers.size != words.size) return null
        if (columns.firstOrNull() != Column.DATE || columns.distinct() != columns ||
            !columns.containsAll(listOf(Column.DATE, Column.DESCRIPTION, Column.DEBIT, Column.CREDIT))) return null
        // A description must precede monetary columns; unrelated headers are not guessed.
        if (columns.indexOf(Column.DESCRIPTION) > minOf(columns.indexOf(Column.DEBIT), columns.indexOf(Column.CREDIT))) return null
        if (headers.zipWithNext().any { (a, b) -> a.second.right >= b.second.left }) return null
        return Table(headers)
    }

    private fun parseTable(words: List<DocumentWord>, table: Table, date: LocalDate, currency: String, row: Int): StatementRow? {
        val cells = table.cells(words)
        if (parseDate(cells[Column.DATE].orEmpty()) != date) return null
        val debitRaw = cells[Column.DEBIT].orEmpty().stripCurrencies()
        val creditRaw = cells[Column.CREDIT].orEmpty().stripCurrencies()
        val debit = columnAmount(debitRaw) ?: return null
        val credit = columnAmount(creditRaw) ?: return null
        val isDebit = DraftValidator.positiveAmount(debit) != null
        val isCredit = DraftValidator.positiveAmount(credit) != null
        if (isDebit == isCredit) return null
        val description = cells[Column.DESCRIPTION]?.takeIf { it.isNotBlank() } ?: return null
        if (decimalToken.containsMatchIn(description) || signedWithoutDate.containsMatchIn(description)) return null
        val ref = cells[Column.REFERENCE]?.takeIf { it.isNotBlank() && it != "-" }
        if (ref != null && !Regex("""[\w-]{1,128}""").matches(ref)) return null
        return StatementRow(row, date, description.take(500), if (isDebit) debit else credit, currency,
            if (isDebit) MovementKind.EXPENSE else MovementKind.INCOME, ref)
    }

    private fun parseSigned(body: String, date: LocalDate, currency: String, row: Int): StatementRow? {
        val refMatches = reference.findAll(body).toList()
        if (refMatches.size > 1) return null
        val raw = body.replace(reference, "").stripCurrencies()
        val normalized = normalize(raw)
        if (normalized.length != raw.length) return null
        val prefix = signedAmount.find(normalized)
        val suffix = trailingKind.find(normalized)
        val match = prefix ?: suffix ?: return null
        val kind = if (prefix != null) match.groupValues[1] else match.groupValues[2]
        val amount = decimal(if (prefix != null) match.groupValues[2] else match.groupValues[1])
            ?.takeIf { DraftValidator.positiveAmount(it) != null } ?: return null
        val description = raw.substring(0, match.range.first).trim().takeIf { it.isNotBlank() } ?: return null
        if (decimalToken.containsMatchIn(description) || signedWithoutDate.containsMatchIn(description)) return null
        return StatementRow(row, date, description.take(500), amount, currency,
            if (kind in setOf("-", "debito", "cargo", "debit", "dr")) MovementKind.EXPENSE else MovementKind.INCOME,
            refMatches.firstOrNull()?.groupValues?.get(1))
    }

    // Blank, dash and explicit zero are the only empty-column representations supported.
    private fun columnAmount(raw: String): String? {
        if (raw.isBlank() || raw == "-") return "0"
        return decimal(raw)?.takeIf { it.all { c -> c == '0' || c == '.' } || DraftValidator.positiveAmount(it) != null }
    }

    private fun decimal(raw: String): String? {
        // Reject a single three-digit separator (1,234 may mean 1234 or 1.234).
        return when {
            Regex("""\d{1,18}""").matches(raw) -> raw
            Regex("""\d{1,18}[.,]\d{1,2}""").matches(raw) -> raw.replace(',', '.')
            Regex("""\d{1,3}(?:,\d{3})+\.\d{1,2}""").matches(raw) -> raw.replace(",", "")
            Regex("""\d{1,3}(?:\.\d{3})+,\d{1,2}""").matches(raw) -> raw.replace(".", "").replace(',', '.')
            else -> null
        }
    }

    private fun parseDate(raw: String): LocalDate? = runCatching {
        if (Regex("""\d{4}-\d{1,2}-\d{1,2}""").matches(raw)) {
            val (y, m, d) = raw.split('-').map(String::toInt)
            LocalDate(y, m, d)
        } else if (Regex("""\d{1,2}[/.-]\d{1,2}[/.-]\d{4}""").matches(raw)) {
            val (d, m, y) = raw.split('/', '.', '-').map(String::toInt)
            LocalDate(y, m, d)
        } else null
    }.getOrNull()

    private fun String.stripCurrencies() = replace(currencyTokens, "").trim().replace(Regex("""\s+"""), " ")
    private fun currencyCode(token: String, expected: String): String = when (token.uppercase()) {
        "BS", "BS." -> "VES"
        "US\$" -> "USD"
        "R\$" -> "BRL"
        "€" -> "EUR"
        "£" -> "GBP"
        "¥" -> "JPY"
        "₮" -> "USDT"
        // The symbol is ambiguous across countries. The user must confirm the document currency.
        "\$" -> expected.takeIf { it == "USD" }.orEmpty()
        else -> token.uppercase()
    }
    private fun normalize(raw: String): String = raw.lowercase()
        .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u')
}
