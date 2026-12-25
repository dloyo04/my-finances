package com.nomoney.android.glyph

import java.io.ByteArrayInputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** The eleven Retro Hardware states. A draft is deliberately distinct from a saved entry. */
enum class GlyphVisualState {
    IDLE,
    VOICE_RECORDING,
    VOICE_PROCESSING,
    VOICE_DRAFT_READY,
    TRANSACTION_SAVED,
    VOICE_ERROR,
    NOTIF_BANK,
    PAYMENT_PENDING,
    NOTIF_BUDGET,
    NOTIF_GOAL,
    NOTIF_DUE,
}

/** Compact immutable frame atlas. Decompress each clip once, on its first use. */
internal class RetroClip(
    private val frameCount: Int,
    private val intervalMs: Int,
    encoded: Array<String>,
) {
    val durationMs: Long = frameCount.toLong() * intervalMs
    private val bytes = GZIPInputStream(ByteArrayInputStream(Base64.getDecoder().decode(encoded.joinToString(""))))
        .use { it.readBytes() }
        .also { require(it.size == frameCount * 489) { "Invalid Glyph frame atlas" } }

    fun frame(timeSec: Float): IntArray {
        val timeMs = if (timeSec.isFinite()) (timeSec.toDouble() * 1000.0).roundToLongSafe() else 0L
        val index = (Math.floorMod(timeMs, durationMs) / intervalMs).toInt()
        val start = index * 489
        return IntArray(489) { bytes[start + it].toInt() and 0xff }
    }

    private fun Double.roundToLongSafe(): Long = kotlin.math.round(this).toLong()
}

/**
 * Frame-based Retro Hardware renderer for the Phone (3). The name is retained for existing
 * callers, but the previous volumetric shaders have been removed.
 *
 * Artwork is authored as packed 8-bit frames with 489 LEDs. The native SDK consumes a 625-cell
 * square with 12-bit PWM: expand by exact row pattern and keep all nonexistent LEDs dark.
 */
object GlyphMatrixShaderRenderer {
    const val MATRIX_SIZE = 25
    const val CELL_COUNT = MATRIX_SIZE * MATRIX_SIZE
    private const val MAX_LED_BRIGHTNESS = 4095
    private val rowWidths = intArrayOf(7,11,15,17,19,21,21,23,23,25,25,25,25,25,25,25,23,23,21,21,19,17,15,11,7)
    private val positions = rowWidths.flatMapIndexed { y, width ->
        val start = (MATRIX_SIZE - width) / 2
        (start until start + width).map { x -> y * MATRIX_SIZE + x }
    }.toIntArray()
    private val active = positions.toSet()

    internal fun activeLedPositions(): List<Int> = positions.toList()

    fun durationMs(state: GlyphVisualState): Long = RetroGlyphFrames.clip(state).durationMs

    fun renderFrame(
        state: GlyphVisualState,
        timeSec: Float,
        voiceRms: Float = 0.35f,
        budgetPercent: Int? = null,
        aod: Boolean = false,
    ): IntArray {
        // Static, dim AOD. The previous shader animated against the global time even in AOD.
        val time = if (aod) 0f else timeSec
        val source = if (state == GlyphVisualState.NOTIF_BUDGET) RetroGlyphFrames.meterFace
        else RetroGlyphFrames.clip(state)
        val packed = source.frame(time)
        val pixels = IntArray(CELL_COUNT)
        for (i in positions.indices) pixels[positions[i]] = packed[i]

        if (state == GlyphVisualState.VOICE_RECORDING) {
            // These five LEDs sit in the original cassette label. The reels are unchanged.
            val rms = if (voiceRms.isFinite()) voiceRms.coerceIn(0f, 1f) else 0f
            val bars = (rms * 5).roundToInt()
            for (i in 0..4) pixels[8 * MATRIX_SIZE + 15 + i] = if (!aod && i < bars) 220 else 40
        }
        if (state == GlyphVisualState.NOTIF_BUDGET && budgetPercent != null) {
            drawBudgetNeedle(pixels, budgetPercent)
        }

        // Full PWM is reserved for the most brilliant details; AOD uses a quarter of the level.
        return IntArray(CELL_COUNT) { index ->
            val pwm = (pixels[index] * MAX_LED_BRIGHTNESS + 127) / 255
            if (aod) pwm / 4 else pwm
        }
    }

    /** The pointer positions are calibrated to the actual etched meter face. No invented usage. */
    private fun drawBudgetNeedle(pixels: IntArray, percent: Int) {
        val ratio = percent.coerceIn(0, 100) / 100.0
        val angle = PI * 0.8 + ratio * PI * 1.4
        for (step in 0..12) {
            val r = 6.3 * step / 12.0
            val x = (12 + r * cos(angle)).roundToInt()
            val y = (12 + r * sin(angle)).roundToInt()
            val index = y * MATRIX_SIZE + x
            if (index in active) pixels[index] = 247
        }
        // Restore the pivot, which sits on top of the needle in the concept.
        pixels[12 * MATRIX_SIZE + 12] = 232
        for (x in 9..15 step 2) {
            pixels[18 * MATRIX_SIZE + x] = if (percent >= 100) 220 else 80
        }
    }
}
