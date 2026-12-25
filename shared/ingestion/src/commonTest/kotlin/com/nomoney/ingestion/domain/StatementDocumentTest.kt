package com.nomoney.ingestion.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StatementDocumentTest {
    private fun line(vararg words: Pair<Int, String>): List<DocumentWord> =
        words.map { (left, text) -> DocumentWord(text, left, 0, left + text.length * 6, 10) }

    private fun rows(vararg lines: List<DocumentWord>): List<DocumentWord> =
        lines.flatMapIndexed { index, words -> words.map { it.copy(top = index * 30, bottom = index * 30 + 10) } }

    @Test
    fun `signed lines preserve decimal value and date`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "17/12/2026", 100 to "Café", 180 to "-1.234,56", 250 to "VES"),
            line(0 to "2026-12-18", 100 to "Nómina", 180 to "+5,100.25", 250 to "VES"),
        )), "VES")
        assertTrue(preview.errors.isEmpty())
        assertEquals(listOf("1234.56", "5100.25"), preview.rows.map { it.amount })
        assertEquals(listOf(MovementKind.EXPENSE, MovementKind.INCOME), preview.rows.map { it.kind })
        assertEquals(LocalDate(2026, 12, 17), preview.rows[0].date)
    }

    @Test
    fun `aligned debit and credit columns are distinct from balance`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "Fecha", 100 to "Concepto", 220 to "Débito", 320 to "Crédito", 420 to "Saldo"),
            line(0 to "01/12/2026", 100 to "Café", 220 to "12,50", 320 to "0,00", 420 to "300,00"),
            line(0 to "02/12/2026", 100 to "Nómina", 320 to "500,00", 420 to "800,00"),
        )), "VES")
        assertTrue(preview.errors.isEmpty())
        assertEquals(listOf("12.50", "500.00"), preview.rows.map { it.amount })
        assertEquals(listOf(MovementKind.EXPENSE, MovementKind.INCOME), preview.rows.map { it.kind })
    }

    @Test
    fun `unsigned amount without column evidence is rejected`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "01/12/2026", 100 to "Café", 220 to "12,50", 420 to "300,00"),
        )), "VES")
        assertTrue(preview.rows.isEmpty())
        assertEquals(1, preview.errors.size)
    }

    @Test
    fun `conflicting explicit currency is rejected`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "01/12/2026", 100 to "Pago", 220 to "-5,00", 420 to "USD"),
        )), "VES")
        assertTrue(preview.rows.isEmpty())
        assertEquals(1, preview.errors.size)
    }

    @Test
    fun `both movement columns populated is ambiguous`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "Fecha", 100 to "Concepto", 220 to "Débito", 320 to "Crédito", 420 to "Saldo"),
            line(0 to "01/12/2026", 100 to "Café", 220 to "12,50", 320 to "1,00", 420 to "300,00"),
        )), "VES")
        assertTrue(preview.rows.isEmpty())
        assertEquals(1, preview.errors.size)
    }

    @Test
    fun `identical rows at different positions remain separate`() {
        val page = rows(
            line(0 to "01/12/2026", 100 to "Café", 220 to "-12,50"),
            line(0 to "01/12/2026", 100 to "Café", 220 to "-12,50"),
        )
        val preview = StatementDocument.parse(listOf(page, page), "VES")
        assertTrue(preview.errors.isEmpty())
        assertEquals(4, preview.rows.map { it.rowNumber }.distinct().size)
    }

    @Test
    fun `summary balances are not movements`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "01/12/2026", 100 to "Saldo inicial", 220 to "+300,00"),
            line(0 to "02/12/2026", 100 to "Pago", 220 to "-12,50"),
            line(0 to "31/12/2026", 100 to "Saldo final", 220 to "+287,50"),
        )), "VES")
        assertTrue(preview.errors.isEmpty())
        assertEquals(1, preview.rows.size)
        assertEquals("12.50", preview.rows.single().amount)
    }

    @Test
    fun `ambiguous decimal grouping is not guessed`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "01/12/2026", 100 to "Pago", 220 to "-1,234"),
        )), "VES")
        assertTrue(preview.rows.isEmpty())
        assertEquals(1, preview.errors.size)
    }

    @Test
    fun `references survive and malformed dates block staging`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "01/12/2026", 100 to "Pago REF:1234", 220 to "-1,50"),
            line(0 to "32/12/2026", 100 to "Pago", 220 to "-1,50"),
        )), "VES")
        assertEquals("1234", preview.rows.single().reference)
        assertEquals(1, preview.errors.size)
    }

    @Test
    fun `empty recognition cannot look like successful zero movements`() {
        val preview = StatementDocument.parse(listOf(emptyList()), "VES")
        assertTrue(preview.rows.isEmpty())
        assertTrue(preview.errors.isNotEmpty())
    }

    @Test
    fun `an explicit document currency mismatch is surfaced`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "Moneda:", 80 to "USD"),
            line(0 to "01/12/2026", 100 to "Pago", 220 to "-1,50"),
        )), "VES")
        assertTrue(preview.errors.any { it.message.contains("moneda") })
    }

    @Test
    fun `a table movement with a missing date is not silently dropped`() {
        val preview = StatementDocument.parse(listOf(rows(
            line(0 to "Fecha", 100 to "Concepto", 220 to "Débito", 320 to "Crédito", 420 to "Saldo"),
            line(100 to "Pago", 220 to "12,50", 420 to "300,00"),
        )), "VES")
        assertTrue(preview.rows.isEmpty())
        assertEquals(1, preview.errors.size)
    }

    @Test
    fun `repeated explicit references across pages are surfaced`() {
        val page = rows(line(0 to "01/12/2026", 100 to "Pago REF:123", 220 to "-12,50"))
        val preview = StatementDocument.parse(listOf(page, page), "VES")
        assertEquals(2, preview.rows.size)
        assertTrue(preview.errors.any { it.message.contains("Referencia repetida") })
    }
}
