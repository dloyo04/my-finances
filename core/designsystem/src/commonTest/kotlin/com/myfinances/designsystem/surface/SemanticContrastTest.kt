package com.myfinances.designsystem.surface

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.myfinances.designsystem.color.darkBiyuyoSemanticColors
import com.myfinances.designsystem.color.lightBiyuyoSemanticColors
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The semantic-chip contrast gate: for every role whose [com.myfinances.designsystem.color.SemanticColors.bg]
 * is non-null (income, expense, transfer, adjustment — never `destructive`,
 * which is an action accent, not a pale container, and so never renders as a
 * filled chip and has no `bg` to check), assert its `fg`-on-`bg` pair against
 * the same two-tier bar [ContrastTest] already applies to the Card
 * composite: essential text at AA 4.5:1, large-or-tertiary text at 3:1.
 *
 * Unlike [ContrastTest]'s glass-over-mesh composite, every semantic `bg`
 * token is already fully opaque (`Color(0xFFxxxxxx)`), so there is no
 * translucent layer underneath to `compositeOver` — `luminance()` is taken
 * directly on `fg` and `bg`.
 *
 * Measuring honestly (not guessing a tier) surfaced a real gap: in the light
 * theme, `expense` (`2.85:1`), `transfer` (`2.61:1`), and now `adjustment`
 * (`~2.44:1`) all fall BELOW the 3:1 large-text tier — not merely below the
 * 4.5:1 essential tier the design brief anticipated for those pairings. All
 * three are exact-token pairings from the already-merged, already-tested
 * palette (see `SemanticColorsTest`); this designsystem-only change
 * deliberately does not alter that palette (out of scope — see the design's
 * Decision 0), so these three pairings are recorded as a known, un-passing
 * gap rather than forced into a false pass. Every other pairing (light
 * income, and all three dark pairings, including the newly-gated dark
 * `adjustment` at `~7.65:1`) clears the essential 4.5:1 tier outright, so no
 * pairing needs the 3:1 tier in practice.
 */
private const val AA_ESSENTIAL_TEXT = 4.5
private const val AA_LARGE_TEXT = 3.0

/** WCAG 2.1 relative-luminance contrast ratio, mirroring [ContrastTest]'s own. */
private fun contrastRatio(a: Color, b: Color): Double {
    val lighter = maxOf(a.luminance(), b.luminance())
    val darker = minOf(a.luminance(), b.luminance())
    return (lighter + 0.05) / (darker + 0.05)
}

class SemanticContrastTest {
    @Test
    fun `light income fg-on-bg clears the essential AA tier`() {
        val income = lightBiyuyoSemanticColors.income
        val ratio = contrastRatio(income.fg, requireNotNull(income.bg))

        assertTrue(ratio >= AA_ESSENTIAL_TEXT, "light income fg-on-bg contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT")
    }

    @Test
    fun `dark income fg-on-bg clears the essential AA tier`() {
        val income = darkBiyuyoSemanticColors.income
        val ratio = contrastRatio(income.fg, requireNotNull(income.bg))

        assertTrue(ratio >= AA_ESSENTIAL_TEXT, "dark income fg-on-bg contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT")
    }

    @Test
    fun `dark expense fg-on-bg clears the essential AA tier`() {
        val expense = darkBiyuyoSemanticColors.expense
        val ratio = contrastRatio(expense.fg, requireNotNull(expense.bg))

        assertTrue(ratio >= AA_ESSENTIAL_TEXT, "dark expense fg-on-bg contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT")
    }

    @Test
    fun `dark transfer fg-on-bg clears the essential AA tier`() {
        val transfer = darkBiyuyoSemanticColors.transfer
        val ratio = contrastRatio(transfer.fg, requireNotNull(transfer.bg))

        assertTrue(ratio >= AA_ESSENTIAL_TEXT, "dark transfer fg-on-bg contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT")
    }

    @Test
    fun `dark adjustment fg-on-bg clears the essential AA tier`() {
        val adjustment = darkBiyuyoSemanticColors.adjustment
        val ratio = contrastRatio(adjustment.fg, requireNotNull(adjustment.bg))

        assertTrue(ratio >= AA_ESSENTIAL_TEXT, "dark adjustment fg-on-bg contrast was $ratio, expected >= $AA_ESSENTIAL_TEXT")
    }

    /**
     * The honest, documented gap: all three pairings measure below even the
     * 3:1 large-text tier. This test locks the measured reality — it does
     * NOT lower the gate to make these pass; it proves the gap is known and
     * stable rather than an unverified assumption. Fixing it means changing
     * the merged semantic palette, which is out of scope for this
     * designsystem-only PR (see this file's class doc and the design's
     * Decision 0) — tracked as a follow-up for the palette owner.
     */
    @Test
    fun `every semantic fg clears AA on its own bg in both themes`() {
        // This test used to assert the OPPOSITE. Under the previous palette
        // light expense, transfer and adjustment all measured BELOW even the
        // large-text tier, and the gap was pinned here as a known defect
        // "tracked as a follow-up for the palette owner" so it could not drift
        // unnoticed. The Bosque palette closed it: every pairing was solved to
        // a measured 4.5:1 rather than picked by eye, so the gate is now a
        // positive assertion instead of a documented failure.
        val themes = listOf(
            "light" to lightBiyuyoSemanticColors,
            "dark" to darkBiyuyoSemanticColors,
        )
        for ((themeName, semantic) in themes) {
            val roles = listOf(
                "income" to semantic.income,
                "expense" to semantic.expense,
                "transfer" to semantic.transfer,
                "adjustment" to semantic.adjustment,
            )
            for ((roleName, role) in roles) {
                val ratio = contrastRatio(role.fg, requireNotNull(role.bg))
                assertTrue(
                    ratio >= AA_ESSENTIAL_TEXT,
                    "$themeName $roleName measures $ratio on its own container, below AA $AA_ESSENTIAL_TEXT",
                )
            }
        }
    }
}
