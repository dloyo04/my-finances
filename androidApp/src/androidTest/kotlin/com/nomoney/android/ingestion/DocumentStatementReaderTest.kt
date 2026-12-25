package com.nomoney.android.ingestion

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.nomoney.ingestion.domain.MovementKind
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Uses the real packaged OCR engine and Android renderer rather than mocked text. */
class DocumentStatementReaderTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val currency = CurrencyCode("USD")
    private val account = Account("demo", "Demo", AccountType.CASH, currency, Money.zero(currency), LocalDate(2026, 1, 1))

    @Test
    fun imageProducesReviewableMovement() = runBlocking {
        val file = File.createTempFile("fixture-", ".png", context.cacheDir)
        try {
            val bitmap = Bitmap.createBitmap(1200, 600, Bitmap.Config.ARGB_8888)
            try {
                drawFixture(Canvas(bitmap), 60f)
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            } finally { bitmap.recycle() }
            assertMovement(DocumentStatementReader(Dispatchers.IO).read(context, Uri.fromFile(file), account))
        } finally { file.delete() }
    }

    @Test
    fun pdfProducesReviewableMovement() = runBlocking {
        val file = File.createTempFile("fixture-", ".pdf", context.cacheDir)
        try {
            val pdf = PdfDocument()
            try {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(600, 300, 1).create())
                drawFixture(page.canvas, 30f)
                pdf.finishPage(page)
                file.outputStream().use(pdf::writeTo)
            } finally { pdf.close() }
            val before = context.cacheDir.listFiles().orEmpty().filter { it.name.startsWith("statement-") }.map { it.name }.toSet()
            assertMovement(DocumentStatementReader(Dispatchers.IO).read(context, Uri.fromFile(file), account))
            assertEquals(before, context.cacheDir.listFiles().orEmpty().filter { it.name.startsWith("statement-") }.map { it.name }.toSet())
        } finally { file.delete() }
    }

    private fun drawFixture(canvas: Canvas, size: Float) {
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = size
        }
        canvas.drawText("2026-12-17 Cafe -12.50 USD", size, size * 3, paint)
    }

    private fun assertMovement(result: LoadedStatement) {
        assertTrue(result.preview.errors.toString(), result.preview.errors.isEmpty())
        val row = result.preview.rows.single()
        assertEquals(LocalDate(2026, 12, 17), row.date)
        assertEquals(MovementKind.EXPENSE, row.kind)
        assertEquals("12.50", row.amount)
        assertEquals("USD", row.currency)
        assertEquals(account.id, result.documentAccountId)
    }
}
