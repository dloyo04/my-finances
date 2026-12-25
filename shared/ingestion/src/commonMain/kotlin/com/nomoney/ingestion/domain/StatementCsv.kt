package com.nomoney.ingestion.domain

import kotlinx.datetime.LocalDate

data class StatementRow(
    val rowNumber: Int,
    val date: LocalDate,
    val description: String,
    val amount: String,
    val currency: String,
    val kind: MovementKind,
    val reference: String?,
)
data class StatementError(val rowNumber: Int, val message: String)
data class StatementPreview(val rows: List<StatementRow>, val errors: List<StatementError>)

/** Explicit portable format: ISO date, description, signed decimal amount, currency, optional reference.
 * Rows are never merged by amount or description. Unsupported bank layouts need a separate adapter.
 */
object StatementCsv {
    private const val MAX_CHARS = 1_000_000
    private const val MAX_ROWS = 500
    private val currency = Regex("""[A-Z]{3,5}""")

    fun parse(raw: String): StatementPreview {
        require(raw.length <= MAX_CHARS) { "Archivo demasiado grande (máximo 1 MB)" }
        val records = records(raw.removePrefix("\uFEFF"))
        require(records.isNotEmpty()) { "El archivo está vacío" }
        val header = records.first().map { it.trim().lowercase() }
        require(header.distinct().size == header.size && listOf("date", "description", "amount", "currency").all { it in header }) {
            "Encabezados requeridos: date,description,amount,currency; reference es opcional"
        }
        require(records.size <= MAX_ROWS + 1) { "Máximo 500 movimientos por archivo" }
        val rows = mutableListOf<StatementRow>()
        val errors = mutableListOf<StatementError>()
        records.drop(1).forEachIndexed { index, record ->
            val row = index + 2
            if (record.all { it.isBlank() }) return@forEachIndexed
            if (record.size != header.size) {
                errors += StatementError(row, "Número incorrecto de columnas")
                return@forEachIndexed
            }
            fun value(name: String) = record.getOrNull(header.indexOf(name))?.trim().orEmpty()
            val date = runCatching { LocalDate.parse(value("date")) }.getOrNull()
            val signed = value("amount")
            val amount = if (signed.startsWith("-") || signed.startsWith("+")) signed.drop(1) else signed
            val description = value("description")
            val code = value("currency")
            if (date == null || DraftValidator.positiveAmount(amount) == null || !currency.matches(code) || description.isBlank()) {
                errors += StatementError(row, "Fecha, monto, moneda o descripción inválidos")
                return@forEachIndexed
            }
            rows += StatementRow(row, date, description.take(500), amount, code, if (signed.startsWith('-')) MovementKind.EXPENSE else MovementKind.INCOME,
                value("reference").takeIf { it.isNotBlank() })
        }
        return StatementPreview(rows, errors)
    }

    private fun records(text: String): List<List<String>> {
        val result = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var closed = false
        var i = 0
        fun endField() { row.add(field.toString()); field.clear(); closed = false }
        fun endRow() { endField(); result.add(row.toList()); row.clear() }
        while (i < text.length) {
            val ch = text[i++]
            if (quoted) {
                if (ch == '"') {
                    if (i < text.length && text[i] == '"') { field.append('"'); i++ }
                    else { quoted = false; closed = true }
                } else field.append(ch)
            } else when (ch) {
                '"' -> { require(field.isEmpty() && !closed) { "Comillas CSV inválidas" }; quoted = true }
                ',' -> endField()
                '\n', '\r' -> { if (ch == '\r' && i < text.length && text[i] == '\n') i++; endRow() }
                else -> { require(!closed) { "Texto después del cierre de comillas" }; field.append(ch) }
            }
        }
        require(!quoted) { "Comillas CSV sin cerrar" }
        if (field.isNotEmpty() || row.isNotEmpty() || closed) endRow()
        return result
    }
}
