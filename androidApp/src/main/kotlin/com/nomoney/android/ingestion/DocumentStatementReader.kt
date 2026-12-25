package com.nomoney.android.ingestion

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.nomoney.ingestion.domain.DocumentWord
import com.nomoney.ingestion.domain.StatementDocument
import com.nomoney.ledger.domain.Account
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Reads visual statement data locally. PDF rendering on every supported API
 * also covers scanned and mixed-content PDFs without trusting an incomplete text layer.
 */
class DocumentStatementReader(private val io: CoroutineDispatcher) {
    suspend fun read(context: Context, uri: Uri, account: Account): LoadedStatement = withContext(io) {
        require(account.archivedAt == null) { "La cuenta está archivada" }
        val bytes = readBounded(context, uri)
        val pdf = bytes.size >= PDF_SIGNATURE.size && bytes.copyOf(PDF_SIGNATURE.size).contentEquals(PDF_SIGNATURE)
        val pages = if (pdf) readPdf(context, bytes) else listOf(recognize(decodeImage(bytes)))
        val preview = StatementDocument.parse(pages, account.currency.value)
        LoadedStatement(preview, StatementImport.hash(bytes), account.id, account.profileId)
    }

    private suspend fun readBounded(context: Context, uri: Uri): ByteArray {
        val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "No se pudo abrir el archivo" }
        return input.use {
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = it.read(buffer)
                if (count < 0) break
                require(output.size() + count <= MAX_BYTES) { "PDF o imagen supera 20 MB" }
                output.write(buffer, 0, count)
            }
            output.toByteArray().also { require(it.isNotEmpty()) { "El archivo está vacío" } }
        }
    }

    private suspend fun readPdf(context: Context, bytes: ByteArray): List<List<DocumentWord>> {
        val temp = File.createTempFile("statement-", ".pdf", context.cacheDir)
        try {
            val descriptor = ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_WRITE)
            // Android descriptors survive unlinking: remove the name before
            // writing financial bytes, including on cancellation or process death.
            if (!temp.delete()) {
                descriptor.close()
                error("No se pudo preparar el documento de forma temporal")
            }
            val pdf = try {
                ParcelFileDescriptor.AutoCloseOutputStream(descriptor.dup()).use { it.write(bytes) }
                Os.lseek(descriptor.fileDescriptor, 0, OsConstants.SEEK_SET)
                PdfRenderer(descriptor)
            } catch (error: Exception) {
                descriptor.close()
                throw IllegalArgumentException("PDF protegido, dañado o incompatible", error)
            }
            return pdf.use { renderer ->
                require(renderer.pageCount in 1..MAX_PAGES) { "Máximo 20 páginas por PDF" }
                val pages = mutableListOf<List<DocumentWord>>()
                var wordCount = 0
                var charCount = 0
                repeat(renderer.pageCount) { index ->
                    currentCoroutineContext().ensureActive()
                    val bitmap = renderer.openPage(index).use { page ->
                        val (width, height) = rasterSize(page.width, page.height)
                        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                            try {
                                it.eraseColor(Color.WHITE)
                                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            } catch (error: Exception) {
                                it.recycle()
                                throw error
                            }
                        }
                    }
                    val words = recognize(bitmap)
                    wordCount += words.size
                    charCount += words.sumOf { it.text.length }
                    require(wordCount <= MAX_WORDS && charCount <= MAX_CHARS) { "Demasiado texto en el documento" }
                    require(words.isNotEmpty()) { "No se pudo leer la página ${index + 1}; recórtala o usa CSV" }
                    pages += words
                }
                pages
            }
        } finally {
            temp.delete()
        }
    }

    private fun decodeImage(bytes: ByteArray): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outMimeType in setOf("image/jpeg", "image/png", "image/webp") &&
            bounds.outWidth > 0 && bounds.outHeight > 0) { "Elige un PDF, JPEG, PNG o WebP válido" }
        return if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                val (width, height) = rasterSize(info.size.width, info.size.height, upscale = false)
                decoder.setTargetSize(width, height)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_RASTER) sample *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)) { "No se pudo decodificar la imagen" }
        }
    }

    private fun rasterSize(width: Int, height: Int, upscale: Boolean = true): Pair<Int, Int> {
        require(width > 0 && height > 0) { "Dimensiones inválidas" }
        val longest = maxOf(width, height)
        val target = if (upscale) MAX_RASTER else minOf(longest, MAX_RASTER)
        val w = (width.toLong() * target / longest).coerceAtLeast(1).toInt()
        val h = (height.toLong() * target / longest).coerceAtLeast(1).toInt()
        require(minOf(w, h) >= 64) { "Imagen o página demasiado estrecha" }
        return w to h
    }

    private suspend fun recognize(bitmap: Bitmap): List<DocumentWord> {
        // Cancellation only cancels the wait, not native recognition. Serialize
        // native tasks across readers and transfer bitmap ownership to completion.
        var acquired = false
        var transferred = false
        try {
            return requireNotNull(withTimeoutOrNull(60_000) {
                OCR_LOCK.lock()
                acquired = true
                suspendCancellableCoroutine { continuation ->
                    val recognizer = try {
                        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    } catch (error: Exception) {
                        continuation.resumeWithException(error)
                        return@suspendCancellableCoroutine
                    }
                    try {
                        val task = recognizer.process(InputImage.fromBitmap(bitmap, 0))
                        transferred = true
                        task.addOnCompleteListener(Executor { it.run() }) { completed ->
                            val result = runCatching {
                                require(completed.isSuccessful) { "No se pudo reconocer el texto" }
                                completed.result.textBlocks.flatMap { block ->
                                    block.lines.flatMap { line ->
                                        line.elements.mapNotNull { element ->
                                            val rect = element.boundingBox ?: return@mapNotNull null
                                            if (rect.width() <= 0 || rect.height() <= 0) return@mapNotNull null
                                            DocumentWord(element.text, rect.left, rect.top, rect.right, rect.bottom)
                                        }
                                    }
                                }
                            }
                            try { recognizer.close() } finally {
                                bitmap.recycle()
                                OCR_LOCK.unlock()
                            }
                            continuation.resumeWith(result)
                        }
                    } catch (error: Exception) {
                        transferred = false
                        recognizer.close()
                        continuation.resumeWithException(error)
                    }
                }
            }) { "El reconocimiento tardó demasiado; prueba una imagen o PDF más pequeño" }
        } finally {
            if (!transferred) {
                bitmap.recycle()
                if (acquired) OCR_LOCK.unlock()
            }
        }
    }

    companion object {
        private val OCR_LOCK = Mutex()
        private const val MAX_BYTES = 20_000_000
        private const val MAX_PAGES = 20
        private const val MAX_RASTER = 2500
        private const val MAX_WORDS = 30_000
        private const val MAX_CHARS = 1_000_000
        private val PDF_SIGNATURE = "%PDF-".encodeToByteArray()
    }
}
