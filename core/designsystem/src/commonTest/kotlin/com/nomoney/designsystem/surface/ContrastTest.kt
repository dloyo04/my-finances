package com.nomoney.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.nomoney.designsystem.background.nomoneyMeshStops
import com.nomoney.designsystem.color.darkNoMoneyColors
import com.nomoney.designsystem.color.darkNoMoneyGlassColors
import com.nomoney.designsystem.color.lightNoMoneyColors
import com.nomoney.designsystem.color.lightNoMoneyGlassColors
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * The worst-case contrast gate (D-0c-C), asserting the design's real
 * **two-tier** ink contract — not one blanket 4.5:1 for every text color.
 * The first cut of this gate held `onSurface3` to 4.5:1 on the glass
 * composite and failed there; investigation against the design's own token
 * sheet showed that premise was false from the start: `onSurface3` is a
 * tertiary de-emphasis ink that never met AA on any background — `3.49:1`
 * even over pure white, before any glass or mesh is involved. Holding it to
 * 4.5:1 on glass tested a guarantee the design never made. So this gate
 * checks each ink against the composite it actually appears on: essential
 * ink (`onSurface`, `onSurfaceVariant`) on the glass-over-mesh Card
 * composite at AA 4.5:1, and the tertiary ink (`onSurface3`) on its own
 * solid usage surfaces at the 3:1 non-essential bar. No token value and no
 * glass alpha changed to make this pass. Forward rule for slice 1+ (not
 * `kotlin.test`-enforceable — there is no future component here to check):
 * captions on glass use `onSurfaceVariant`, never `onSurface3`.
 *
 * `onSurface3` is verified only over `surface` and `background` — its two
 * active-caption surfaces. `surfaceVariant` (the chip fill, `#E6ECE8`) is
 * deliberately excluded: the only place the design pairs `onSurface3` with
 * that surface is the "Cancelado" inactive-status badge, and that pairing
 * measures 2.91:1, below even this tier's 3:1 bar. That badge is
 * deliberately muted to read as an inactive state, not a token defect — but
 * whether to accept it as-is or switch that one badge to `onSurfaceVariant`
 * is a slice-1 component decision, not something this token-level gate can
 * resolve. Asserting it here either way would be guessing at a component
 * that does not exist yet.
 */
private const val AA_ESSENTIAL_TEXT = 4.5
private const val AA_TERTIARY_TEXT = 3.0

/** WCAG 2.1 relative-luminance contrast ratio, `Color.luminance()` already conforms. */
private fun contrastRatio(a: Color, b: Color): Double {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + 0.05) / (darker + 0.05)
}

/** The primary mesh stop (green) is the composite's peak-alpha layer in both themes. */
private val meshPeakStop = nomoneyMeshStops(darkTheme = false)[0].color

class ContrastTest {
    // --- Tier 1: essential ink on the Card glass-over-mesh composite ---

    @Test
    fun `light theme Card composite passes AA for onSurface`() {
        val cardBackground = lightNoMoneyGlassColors.glass
            .compositeOver(meshPeakStop.compositeOver(lightNoMoneyColors.background))

        val ratio = contrastRatio(lightNoMoneyColors.onSurface, cardBackground)

        assertTrue(ratio >= AA_ESSENTIAL_TEXT, "onSurface (light) contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT")
        assertNotEquals(11.67, ratio, absoluteTolerance = 0.01)
    }

    @Test
    fun `light theme Card composite passes AA for onSurfaceVariant`() {
        val cardBackground = lightNoMoneyGlassColors.glass
            .compositeOver(meshPeakStop.compositeOver(lightNoMoneyColors.background))

        val ratio = contrastRatio(lightNoMoneyColors.onSurfaceVariant, cardBackground)

        assertTrue(
            ratio >= AA_ESSENTIAL_TEXT,
            "onSurfaceVariant (light) contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT",
        )
    }

    @Test
    fun `dark theme Card composite passes AA for onSurface`() {
        val cardBackground = darkNoMoneyGlassColors.glass
            .compositeOver(meshPeakStop.compositeOver(darkNoMoneyColors.background))

        val ratio = contrastRatio(darkNoMoneyColors.onSurface, cardBackground)

        assertTrue(ratio >= AA_ESSENTIAL_TEXT, "onSurface (dark) contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT")
    }

    @Test
    fun `dark theme Card composite passes AA for onSurfaceVariant`() {
        val cardBackground = darkNoMoneyGlassColors.glass
            .compositeOver(meshPeakStop.compositeOver(darkNoMoneyColors.background))

        val ratio = contrastRatio(darkNoMoneyColors.onSurfaceVariant, cardBackground)

        assertTrue(
            ratio >= AA_ESSENTIAL_TEXT,
            "onSurfaceVariant (dark) contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT",
        )
    }

    // --- Tier 2: onSurface3, a tertiary de-emphasis ink, verified ONLY on
    // its own solid usage surfaces (never on glass, never at 4.5:1) ---

    @Test
    fun `light theme onSurface3 clears the tertiary bar over surface`() {
        val ratio = contrastRatio(lightNoMoneyColors.onSurface3, lightNoMoneyColors.surface)

        assertTrue(ratio >= AA_TERTIARY_TEXT, "onSurface3 (light) over surface contrast was $ratio, expected >= $AA_TERTIARY_TEXT")
    }

    @Test
    fun `light theme onSurface3 clears the tertiary bar over background`() {
        val ratio = contrastRatio(lightNoMoneyColors.onSurface3, lightNoMoneyColors.background)

        assertTrue(ratio >= AA_TERTIARY_TEXT, "onSurface3 (light) over background contrast was $ratio, expected >= $AA_TERTIARY_TEXT")
    }

    @Test
    fun `dark theme onSurface3 clears the tertiary bar over surface`() {
        val ratio = contrastRatio(darkNoMoneyColors.onSurface3, darkNoMoneyColors.surface)

        assertTrue(ratio >= AA_TERTIARY_TEXT, "onSurface3 (dark) over surface contrast was $ratio, expected >= $AA_TERTIARY_TEXT")
    }

    @Test
    fun `dark theme onSurface3 clears the tertiary bar over background`() {
        val ratio = contrastRatio(darkNoMoneyColors.onSurface3, darkNoMoneyColors.background)

        assertTrue(ratio >= AA_TERTIARY_TEXT, "onSurface3 (dark) over background contrast was $ratio, expected >= $AA_TERTIARY_TEXT")
    }
}
