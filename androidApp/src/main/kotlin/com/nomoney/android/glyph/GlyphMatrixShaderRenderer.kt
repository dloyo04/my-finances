package com.nomoney.android.glyph

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Visual states rendered on the Nothing Phone (3) 25x25 Glyph Matrix.
 * Every state is continuously animated at 20 fps using volumetric SDF shaders.
 */
enum class GlyphVisualState {
    IDLE,
    VOICE_RECORDING,
    VOICE_CONFIRMED,
    NOTIF_BANK,
    NOTIF_BUDGET,
    NOTIF_GOAL,
    NOTIF_DUE,
}

/**
 * Pure volumetric SDF shader renderer for the 25x25 circular Nothing Phone (3)
 * Glyph Matrix (625 cells, 12-bit PWM luminance 0..4095).
 *
 * Uses smoothstep falloff, 3D specular highlights, negative-space cutouts,
 * wavy liquid fills, and phosphor comet trails so every state feels alive.
 */
object GlyphMatrixShaderRenderer {

    const val MATRIX_SIZE = 25
    const val CELL_COUNT = MATRIX_SIZE * MATRIX_SIZE
    private const val MAX_LED_BRIGHTNESS = 4095f
    private const val CIRCLE_RADIUS_SQ = 12.35f * 12.35f

    /**
     * Renders a single animated frame at [timeSec] into a 625-element `IntArray`
     * with values in `0..4095`.
     *
     * @param voiceRms Normalized microphone energy in `0f..1f` (used by [GlyphVisualState.VOICE_RECORDING]).
     * @param stateElapsedSec Seconds elapsed since entering the current state (used by [GlyphVisualState.VOICE_CONFIRMED]).
     */
    fun renderFrame(
        state: GlyphVisualState,
        timeSec: Float,
        voiceRms: Float = 0.35f,
        stateElapsedSec: Float = 0f,
    ): IntArray {
        val out = IntArray(CELL_COUNT)
        val clampedRms = voiceRms.coerceIn(0f, 1f)

        for (y in 0 until MATRIX_SIZE) {
            val dy = y - 12f
            for (x in 0 until MATRIX_SIZE) {
                val dx = x - 12f
                if (dx * dx + dy * dy > CIRCLE_RADIUS_SQ) continue

                val lum = when (state) {
                    GlyphVisualState.IDLE -> shadeIdle(x.toFloat(), y.toFloat(), dx, dy, timeSec)
                    GlyphVisualState.VOICE_RECORDING -> shadeVoiceOrb(x.toFloat(), y.toFloat(), dx, dy, timeSec, clampedRms)
                    GlyphVisualState.VOICE_CONFIRMED -> shadeConfirmCheck(x.toFloat(), y.toFloat(), dx, dy, stateElapsedSec)
                    GlyphVisualState.NOTIF_BANK -> shadeBankSonar(x.toFloat(), y.toFloat(), dx, dy, timeSec)
                    GlyphVisualState.NOTIF_BUDGET -> shadeBudgetOverflow(x.toFloat(), y.toFloat(), timeSec)
                    GlyphVisualState.NOTIF_GOAL -> shadeGoalSupernova(dx, dy, timeSec)
                    GlyphVisualState.NOTIF_DUE -> shadeDueLiquidDial(x.toFloat(), y.toFloat(), dx, dy, timeSec)
                }

                // Gamma-shape 0..1 luminance to 12-bit hardware LED PWM (0..4095)
                val shaped = lum.coerceIn(0f, 1f).pow(1.45f)
                out[y * MATRIX_SIZE + x] = (shaped * MAX_LED_BRIGHTNESS).toInt().coerceIn(0, 4095)
            }
        }
        return out
    }

    /** 01 · IDLE: Sculpted shaded `$` breathing softly + diagonal phosphor comet sweeping every 2.6s. */
    private fun shadeIdle(x: Float, y: Float, dx: Float, dy: Float, t: Float): Float {
        val r = sqrt(dx * dx + dy * dy)
        val breath = 0.52f + 0.16f * sin(t * 1.9f)
        val bg = 0.11f * (1f - smoothstep(0f, 12.5f, r)) * (0.85f + 0.15f * sin(t * 1.4f))

        val sd = sdfDollar(x, y)
        val dollar = (1f - smoothstep(0.45f, 1.85f, sd)) * breath

        // Comet travels along diagonal (4.5, 4.5) -> (19.5, 19.5) with fading phosphor tail
        val dSlash = distSegment(x, y, 4.5f, 4.5f, 19.5f, 19.5f)
        val sPos = (((x - 4.5f) + (y - 4.5f)) / 30f).coerceIn(0f, 1f)
        val cycle = (t % 2.6f) / 2.6f
        val head = (cycle * 1.35f).coerceIn(0f, 1.35f)
        val behind = head - sPos
        val trail = if (behind in 0f..0.75f) {
            (1f - behind / 0.75f).pow(1.6f)
        } else {
            0f
        }
        val baseSlash = (1f - smoothstep(0.25f, 1.65f, dSlash)) * (0.28f + 0.72f * trail)
        return max(bg + dollar * 0.9f, baseSlash)
    }

    /** 02 · VOICE_RECORDING: 3D acoustic liquid orb + concentric voice ripples driven by live RMS. */
    private fun shadeVoiceOrb(x: Float, y: Float, dx: Float, dy: Float, t: Float, rms: Float): Float {
        val r = sqrt(dx * dx + dy * dy)
        val ang = atan2(dy, dx)
        val energy = 0.25f + rms * 0.75f

        val wobble = (3.8f + energy * 2.1f) +
            (0.55f + energy * 0.45f) * sin(ang * 3f + t * 5.2f) +
            0.35f * cos(ang * 5f - t * 3.8f)
        val core = 1f - smoothstep(wobble - 2.1f, wobble + 1.0f, r)

        // Offset 3D specular highlight orbiting gently
        val specX = 12f - 1.4f * cos(t * 1.7f)
        val specY = 12f - 1.4f * sin(t * 1.7f)
        val rSpec = sqrt((x - specX) * (x - specX) + (y - specY) * (y - specY))
        val spec = (1f - smoothstep(0f, 3.0f, rSpec)) * (0.35f + 0.25f * energy)

        // Two outward-traveling acoustic waves
        val phase1 = (t * 1.35f) % 1f
        val phase2 = ((t * 1.35f) + 0.5f) % 1f
        val rad1 = 4.5f + phase1 * 8.0f
        val rad2 = 4.5f + phase2 * 8.0f
        val rip1 = exp(-((r - rad1) / 1.15f).pow(2)) * (1f - phase1) * (0.45f + 0.45f * energy)
        val rip2 = exp(-((r - rad2) / 1.15f).pow(2)) * (1f - phase2) * (0.35f + 0.45f * energy)

        return (core * 0.78f + spec + rip1 + rip2).coerceIn(0f, 1f)
    }

    /** 03 · VOICE_CONFIRMED: Radial shockwave sweeping outward + sculpted thick checkmark drawing in. */
    private fun shadeConfirmCheck(x: Float, y: Float, dx: Float, dy: Float, elapsed: Float): Float {
        val r = sqrt(dx * dx + dy * dy)
        val progress = (elapsed / 0.45f).coerceIn(0f, 1f)
        val fadeOut = 1f - smoothstep(0.95f, 1.35f, elapsed)

        val waveRad = 2f + (elapsed * 14f).coerceAtMost(13f)
        val wave = exp(-((r - waveRad) / 1.85f).pow(2)) * (1f - smoothstep(0.2f, 1.0f, elapsed)) * 0.75f
        val innerMist = (1f - smoothstep(0f, 10.5f, r)) * 0.14f

        // Animated draw-in of checkmark segments
        val seg1T = (progress * 2.2f).coerceIn(0f, 1f)
        val seg2T = ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f)
        val d1 = if (seg1T > 0f) {
            distSegment(x, y, 6.8f, 12.6f, 6.8f + 3.8f * seg1T, 12.6f + 3.8f * seg1T)
        } else {
            99f
        }
        val d2 = if (seg2T > 0f) {
            distSegment(x, y, 10.6f, 16.4f, 10.6f + 7.2f * seg2T, 16.4f - 8.2f * seg2T)
        } else {
            99f
        }
        val chk = 1f - smoothstep(0.65f, 2.05f, min(d1, d2))
        return max(wave + innerMist, chk) * fadeOut
    }

    /** 04 · NOTIF_BANK: Rotating sonar radar beam with phosphor tail illuminating the sculpted `$`. */
    private fun shadeBankSonar(x: Float, y: Float, dx: Float, dy: Float, t: Float): Float {
        val r = sqrt(dx * dx + dy * dy)
        val ang = atan2(dy, dx)
        val head = ((t * 2.1f) % (2f * PI.toFloat())) - PI.toFloat()
        var diff = head - ang
        val twoPi = 2f * PI.toFloat()
        while (diff < 0f) diff += twoPi
        while (diff >= twoPi) diff -= twoPi

        val sweep = if (diff < 2.2f) {
            (1f - diff / 2.2f).pow(2.1f) * (0.20f + 0.45f * (1f - smoothstep(8.0f, 12.4f, r)))
        } else {
            0f
        }
        val ring = exp(-((r - 11.4f) / 0.75f).pow(2)) * (0.18f + 0.12f * sin(t * 3f))
        val sd = sdfDollar(x, y)
        val dollarMask = 1f - smoothstep(0.40f, 1.65f, sd)
        val dollarLit = dollarMask * (0.36f + 0.64f * (sweep * 2.3f + 0.22f).coerceIn(0f, 1f))
        return max(sweep + ring, dollarLit)
    }

    /** 05 · NOTIF_BUDGET: Wavy rising liquid fill with depth shading + pulsing negative-space `!`. */
    private fun shadeBudgetOverflow(x: Float, y: Float, t: Float): Float {
        val surface = 5.6f + 1.25f * sin(x * 0.46f + t * 3.8f) + 0.45f * cos(x * 0.25f - t * 2.2f)
        val inLiquid = smoothstep(surface - 0.9f, surface + 0.9f, y)
        val crest = exp(-((y - surface) / 1.15f).pow(2)) * 0.38f
        val depthRatio = ((y - surface) / 18f).coerceIn(0f, 1f)
        val depthShade = 0.80f - 0.34f * depthRatio
        val liq = inLiquid * depthShade + crest

        // Heartbeat double-pulse on the rim around the carved negative-space `!`
        val beatCycle = (t % 1.4f) / 1.4f
        val beat = exp(-((beatCycle - 0.15f) / 0.08f).pow(2)) +
            0.7f * exp(-((beatCycle - 0.34f) / 0.09f).pow(2))

        val dBar = distSegment(x, y, 12f, 8.4f, 12f, 14.3f)
        val dDot = sqrt((x - 12f) * (x - 12f) + (y - 17.6f) * (y - 17.6f))
        val dEx = min(dBar, dDot)
        val cutout = 1f - smoothstep(1.05f, 1.85f, dEx)
        val rim = exp(-((dEx - 2.15f) / 0.75f).pow(2)) * (0.28f + 0.42f * beat)
        return ((liq + rim) * (1f - cutout * 0.95f)).coerceIn(0f, 1f)
    }

    /** 06 · NOTIF_GOAL: Rotating supernova diamond star + radiant particle burst. */
    private fun shadeGoalSupernova(dx: Float, dy: Float, t: Float): Float {
        val r = sqrt(dx * dx + dy * dy)
        val ang = atan2(dy, dx)

        // Gently rotate star axes
        val rot = t * 0.75f
        val rx = dx * cos(rot) - dy * sin(rot)
        val ry = dx * sin(rot) + dy * cos(rot)
        val pulse = 0.88f + 0.18f * sin(t * 3.4f)
        val starShape = abs(rx).pow(0.72f) + abs(ry).pow(0.72f)
        val star = (1f - smoothstep(2.5f * pulse, 6.2f * pulse, starShape)) * 0.95f
        val halo = exp(-(r * r) / 34f) * (0.38f + 0.12f * sin(t * 2.5f))

        // Radiant spark bursts traveling outward
        val burst = (t * 0.9f) % 1f
        val burstRad = 4.5f + burst * 8.0f
        val rays = max(0f, cos((ang - rot) * 4f + 0.785f)).pow(5f) *
            exp(-((r - burstRad) / 2.0f).pow(2)) * (1f - burst * 0.75f) * 0.85f

        return (star + halo + rays).coerceIn(0f, 1f)
    }

    /** 07 · NOTIF_DUE: Liquid radial dial sweeping smoothly clockwise with glowing leading hand. */
    private fun shadeDueLiquidDial(x: Float, y: Float, dx: Float, dy: Float, t: Float): Float {
        val r = sqrt(dx * dx + dy * dy)
        val twoPi = 2f * PI.toFloat()
        var ang = atan2(dx, -dy)
        if (ang < 0f) ang += twoPi

        val handAng = (t * 1.45f) % twoPi
        var behind = handAng - ang
        if (behind < 0f) behind += twoPi

        // 240-degree luminous liquid arc trailing behind the hand
        val arcLen = 4.2f
        val inArc = if (behind <= arcLen) {
            0.16f + 0.76f * (1f - behind / arcLen).pow(1.4f)
        } else {
            0.05f
        }
        val discMask = smoothstep(3.0f, 4.5f, r) * (1f - smoothstep(9.8f, 11.2f, r))

        val hx = 12f + sin(handAng) * 9.6f
        val hy = 12f - cos(handAng) * 9.6f
        val hand = 1f - smoothstep(0.35f, 1.35f, distSegment(x, y, 12f, 12f, hx, hy))
        val hub = (1f - smoothstep(1.2f, 2.4f, r)) * 0.92f
        return max(inArc * discMask, max(hand, hub))
    }

    private fun sdfDollar(x: Float, y: Float): Float {
        val dStem = distSegment(x, y, 12f, 4.2f, 12f, 19.8f)
        var dUpper = abs(sqrt((x - 12f) * (x - 12f) + (y - 8.8f) * (y - 8.8f)) - 3.3f)
        if (x > 12.6f && y > 8.8f) dUpper = 9f
        var dLower = abs(sqrt((x - 12f) * (x - 12f) + (y - 15.2f) * (y - 15.2f)) - 3.3f)
        if (x < 11.4f && y < 15.2f) dLower = 9f
        val dBridge = distSegment(x, y, 9.5f, 11.2f, 14.5f, 12.8f)
        return min(min(dStem, dBridge), min(dUpper, dLower))
    }

    private fun distSegment(px: Float, py: Float, ax: Float, ay: Float, bx: Float, by: Float): Float {
        val pax = px - ax
        val pay = py - ay
        val bax = bx - ax
        val bay = by - ay
        val denom = max(0.0001f, bax * bax + bay * bay)
        val h = ((pax * bax + pay * bay) / denom).coerceIn(0f, 1f)
        val dx = pax - bax * h
        val dy = pay - bay * h
        return sqrt(dx * dx + dy * dy)
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
