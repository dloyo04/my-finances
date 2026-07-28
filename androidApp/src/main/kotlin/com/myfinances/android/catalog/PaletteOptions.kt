package com.myfinances.android.catalog

import androidx.compose.ui.graphics.Color
import com.myfinances.designsystem.color.BiyuyoColors
import com.myfinances.designsystem.color.BiyuyoSemanticColors
import com.myfinances.designsystem.color.SemanticColors
import com.myfinances.designsystem.color.darkBiyuyoColors
import com.myfinances.designsystem.color.darkBiyuyoSemanticColors
import com.myfinances.designsystem.color.lightBiyuyoColors
import com.myfinances.designsystem.color.lightBiyuyoSemanticColors

/**
 * A complete candidate palette for on-device comparison — surface roles,
 * semantic roles, and the mesh trio, in both themes. Exploration only: these
 * live in the catalog, NOT in `:core:designsystem`, so trying directions costs
 * nothing. The chosen one gets written into the design system properly.
 *
 * Every candidate (unlike the shipped palette) obeys three rules the current
 * one breaks:
 *  1. `primary` and `income` are different hue families — otherwise every
 *     primary button reads as an income indicator.
 *  2. Text and surface share an undertone — no navy type on green surfaces.
 *  3. Each semantic `fg` clears 3:1 against its own `bg`.
 */
data class CatalogPalette(
    val name: String,
    val lightColors: BiyuyoColors,
    val darkColors: BiyuyoColors,
    val lightSemantic: BiyuyoSemanticColors,
    val darkSemantic: BiyuyoSemanticColors,
    val mesh: List<Color>,
    /**
     * Optional dark-theme mesh trio. The mesh composites its stops at fixed
     * low alphas (0.24 / 0.20 / 0.12), so a stop only shows if it contrasts
     * with the background UNDER it — and the two themes sit at opposite ends
     * of the luminance range. A dark, desaturated stop that reads as a tint on
     * a white canvas is simply invisible on a near-black one. Palettes whose
     * mesh must stay legible in both themes override this; the rest fall back
     * to [mesh].
     */
    val meshDark: List<Color>? = null,
    /**
     * The palette's SECOND brand color — the one that is neither `primary` nor
     * a money semantic. It exists so a candidate can spread its supporting hue
     * across neutral controls (progress, sliders, filter pills) instead of
     * confining it to the one semantic role that happens to own it.
     *
     * Defaults to the transfer color, which for most candidates already IS the
     * off-brand accent; palettes whose accent is spoken for elsewhere override.
     */
    val accentLight: Color? = null,
    val accentDark: Color? = null,
) {
    fun colors(dark: Boolean): BiyuyoColors = if (dark) darkColors else lightColors
    fun semantic(dark: Boolean): BiyuyoSemanticColors = if (dark) darkSemantic else lightSemantic
    fun meshFor(dark: Boolean): List<Color> = if (dark) meshDark ?: mesh else mesh
    fun accent(dark: Boolean): Color =
        (if (dark) accentDark else accentLight) ?: semantic(dark).transfer.fg
}

/**
 * Shared semantic sets. Money-in stays green and money-out stays red across
 * every candidate — those two are near-universal conventions and not the part
 * under review; what changes per candidate is the BRAND hue and the roles that
 * would collide with it (a cyan brand pushes transfer to purple, an orange
 * brand pushes expense to rose).
 */
// Every value below was solved to a measured WCAG AA 4.5:1 against BOTH its
// own container and the plain surface (an amount rendered as text on a card),
// not eyeballed. The shipped palette fails that bar on three roles.
private val greenIncomeLight = SemanticColors(fg = Color(0xFF147C3B), bg = Color(0xFFDFF3E7))
private val greenIncomeDark = SemanticColors(fg = Color(0xFF4ADE80), bg = Color(0xFF123322))
private val amberAdjustLight = SemanticColors(fg = Color(0xFF9C5F07), bg = Color(0xFFFAEFD6))
private val amberAdjustDark = SemanticColors(fg = Color(0xFFFBBF24), bg = Color(0xFF33260B))
private val destructiveLight = SemanticColors(fg = Color(0xFFB91C1C), bg = null)
private val destructiveDark = SemanticColors(fg = Color(0xFFF87171), bg = null)

/**
 * Money-out stays in the CORAL family rather than a pure red: a hard red on
 * every expense reads as an alarm in an app opened daily. Deepened only as far
 * as AA demanded, so it keeps the warmer coral character.
 */
private val coralExpenseLight = SemanticColors(fg = Color(0xFFBA412C), bg = Color(0xFFFCE7E1))
private val coralExpenseDark = SemanticColors(fg = Color(0xFFFCA98F), bg = Color(0xFF3B1F18))

private val blueTransferLight = SemanticColors(fg = Color(0xFF1D4ED8), bg = Color(0xFFDEE8FD))
private val blueTransferDark = SemanticColors(fg = Color(0xFF93B4FD), bg = Color(0xFF1B2540))

/**
 * The indigo-leaning periwinkle of the Bosque candidate. Kept apart from
 * [purpleTransferLight]'s vivid violet: this one is a desaturated, inky purple
 * that belongs to the same restrained family as that palette's pine `primary`.
 */
private val periwinkleTransferLight = SemanticColors(fg = Color(0xFF4A4C80), bg = Color(0xFFE4E5F5))
private val periwinkleTransferDark = SemanticColors(fg = Color(0xFFB5B9F0), bg = Color(0xFF21223D))
private val purpleTransferLight = SemanticColors(fg = Color(0xFF7C3AED), bg = Color(0xFFEBE1FE))
private val purpleTransferDark = SemanticColors(fg = Color(0xFFC4B5FD), bg = Color(0xFF241B3D))
private val tealTransferLight = SemanticColors(fg = Color(0xFF0E708B), bg = Color(0xFFD7EEF5))
private val tealTransferDark = SemanticColors(fg = Color(0xFF67E8F9), bg = Color(0xFF12313A))

/**
 * A bluer green for candidates whose brand is itself yellow-green (Lima):
 * the shared [greenIncomeLight] would sit too close to that brand hue and
 * re-create the very `primary`/`income` collision these candidates fix.
 */
private val emeraldIncomeLight = SemanticColors(fg = Color(0xFF047857), bg = Color(0xFFD6F1E7))
private val emeraldIncomeDark = SemanticColors(fg = Color(0xFF34D399), bg = Color(0xFF0D3328))

// There is no longer an "Actual" entry. It existed as the shipped baseline to
// compare candidates against, reading `lightBiyuyoColors` and friends straight
// from `:core:designsystem` — but those tokens now HOLD Bosque, so it rendered
// identically to the [bosque] entry below and switching between the two did
// nothing visible. What it did still carry was the previous mesh trio
// (`#1F6F54 #2F6FB0 #E0654F`), which is no longer shipped either, so keeping it
// would have shown a stale backdrop under a current palette.
//
/** Deep navy — classic finance trust, but saturated instead of washed out. */
private val medianoche = CatalogPalette(
    name = "Medianoche",
    lightColors = BiyuyoColors(
        background = Color(0xFFF1F4F9),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE5EAF3),
        surface3 = Color(0xFFD6DEEC),
        onSurface = Color(0xFF111C2E),
        onSurfaceVariant = Color(0xFF45536B),
        onSurface3 = Color(0xFF7A879C),
        outline = Color(0xFFDAE1EC),
        outlineSoft = Color(0xFFEAEEF5),
        primary = Color(0xFF1E40AF),
    ),
    darkColors = BiyuyoColors(
        background = Color(0xFF0A0F1A),
        surface = Color(0xFF121A2A),
        surfaceVariant = Color(0xFF1A2438),
        surface3 = Color(0xFF253149),
        onSurface = Color(0xFFE6ECF5),
        onSurfaceVariant = Color(0xFFA3B0C6),
        onSurface3 = Color(0xFF74829A),
        outline = Color(0xFF253149),
        outlineSoft = Color(0xFF1A2438),
        primary = Color(0xFF60A5FA),
    ),
    // Navy brand pushes transfer off blue — otherwise a transfer chip and a
    // primary action would read as the same thing.
    lightSemantic = BiyuyoSemanticColors(
        greenIncomeLight, coralExpenseLight, purpleTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        greenIncomeDark, coralExpenseDark, purpleTransferDark, amberAdjustDark, destructiveDark,
    ),
    mesh = listOf(Color(0xFF1E40AF), Color(0xFF0EA5E9), Color(0xFF8B5CF6)),
)

/** Graphite surfaces with a vivid lime accent — techy and high-energy. */
private val lima = CatalogPalette(
    name = "Lima",
    lightColors = BiyuyoColors(
        background = Color(0xFFF4F5F1),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEAEDE4),
        surface3 = Color(0xFFDCE1D2),
        onSurface = Color(0xFF1A1D14),
        onSurfaceVariant = Color(0xFF4F5544),
        onSurface3 = Color(0xFF838A74),
        outline = Color(0xFFE1E5D9),
        outlineSoft = Color(0xFFEFF1EA),
        primary = Color(0xFF4D7C0F),
    ),
    darkColors = BiyuyoColors(
        background = Color(0xFF101208),
        surface = Color(0xFF191C0F),
        surfaceVariant = Color(0xFF232717),
        surface3 = Color(0xFF333823),
        onSurface = Color(0xFFEEF2E2),
        onSurfaceVariant = Color(0xFFB4BCA0),
        onSurface3 = Color(0xFF828A70),
        outline = Color(0xFF333823),
        outlineSoft = Color(0xFF232717),
        primary = Color(0xFF84CC16),
    ),
    lightSemantic = BiyuyoSemanticColors(
        emeraldIncomeLight, coralExpenseLight, blueTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        emeraldIncomeDark, coralExpenseDark, blueTransferDark, amberAdjustDark, destructiveDark,
    ),
    mesh = listOf(Color(0xFF4D7C0F), Color(0xFF84CC16), Color(0xFF14B8A6)),
)

/** Violet — creative and modern, calmer than a fuchsia would be. */
private val violeta = CatalogPalette(
    name = "Violeta",
    lightColors = BiyuyoColors(
        background = Color(0xFFF5F3FB),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFECE8F7),
        surface3 = Color(0xFFDFD8F0),
        onSurface = Color(0xFF1C1630),
        onSurfaceVariant = Color(0xFF4F476B),
        onSurface3 = Color(0xFF837AA0),
        outline = Color(0xFFE3DDF2),
        outlineSoft = Color(0xFFF0ECF9),
        primary = Color(0xFF7C3AED),
    ),
    darkColors = BiyuyoColors(
        background = Color(0xFF0F0B1A),
        surface = Color(0xFF18122B),
        surfaceVariant = Color(0xFF221936),
        surface3 = Color(0xFF30244A),
        onSurface = Color(0xFFEDE8F7),
        onSurfaceVariant = Color(0xFFADA1C6),
        onSurface3 = Color(0xFF7D7199),
        outline = Color(0xFF30244A),
        outlineSoft = Color(0xFF221936),
        primary = Color(0xFFA78BFA),
    ),
    // Teal transfer rather than blue: blue sits too near violet to read as a
    // separate role at chip size.
    lightSemantic = BiyuyoSemanticColors(
        greenIncomeLight, coralExpenseLight, tealTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        greenIncomeDark, coralExpenseDark, tealTransferDark, amberAdjustDark, destructiveDark,
    ),
    mesh = listOf(Color(0xFF7C3AED), Color(0xFFC026D3), Color(0xFF3B82F6)),
)

/**
 * A deliberately hueless brand: `primary` is graphite, so color in the UI
 * means ONE thing — semantics. Structurally impossible to collide with
 * `income`, and it lets the money colors carry every bit of the signal.
 */
private val grafito = CatalogPalette(
    name = "Grafito",
    lightColors = BiyuyoColors(
        background = Color(0xFFF5F5F4),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEBEBE9),
        surface3 = Color(0xFFDCDCD9),
        onSurface = Color(0xFF1C1C1A),
        onSurfaceVariant = Color(0xFF52524E),
        onSurface3 = Color(0xFF85857F),
        outline = Color(0xFFE2E2DF),
        outlineSoft = Color(0xFFEFEFED),
        primary = Color(0xFF292524),
    ),
    darkColors = BiyuyoColors(
        background = Color(0xFF0C0C0B),
        surface = Color(0xFF161615),
        surfaceVariant = Color(0xFF201F1E),
        surface3 = Color(0xFF2E2D2B),
        onSurface = Color(0xFFF0F0EE),
        onSurfaceVariant = Color(0xFFADADA6),
        onSurface3 = Color(0xFF7A7A74),
        outline = Color(0xFF2E2D2B),
        outlineSoft = Color(0xFF201F1E),
        // Stays mid-graphite rather than near-white: a Filled button paints
        // its label pure white, which would vanish on a light primary.
        primary = Color(0xFFA8A29E),
    ),
    lightSemantic = BiyuyoSemanticColors(
        greenIncomeLight, coralExpenseLight, blueTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        greenIncomeDark, coralExpenseDark, blueTransferDark, amberAdjustDark, destructiveDark,
    ),
    // The mesh borrows the money colors themselves, so even the backdrop
    // whispers the app's semantics instead of an arbitrary brand hue.
    mesh = listOf(Color(0xFF15803D), Color(0xFF1D4ED8), Color(0xFFC42D1C)),
)

/** Fresh and saturated — the vivid cousin of today's washed forest green. */
private val teal = CatalogPalette(
    name = "Teal",
    lightColors = BiyuyoColors(
        background = Color(0xFFEFF5F6),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE2EDEF),
        surface3 = Color(0xFFD2E1E4),
        onSurface = Color(0xFF0F2126),
        onSurfaceVariant = Color(0xFF446068),
        onSurface3 = Color(0xFF7B959C),
        outline = Color(0xFFD9E7E9),
        outlineSoft = Color(0xFFE9F1F2),
        primary = Color(0xFF077995),
    ),
    darkColors = BiyuyoColors(
        background = Color(0xFF08171A),
        surface = Color(0xFF102227),
        surfaceVariant = Color(0xFF173037),
        surface3 = Color(0xFF204049),
        onSurface = Color(0xFFE3F0F2),
        onSurfaceVariant = Color(0xFF9DB8BE),
        onSurface3 = Color(0xFF6F8990),
        outline = Color(0xFF204049),
        outlineSoft = Color(0xFF173037),
        primary = Color(0xFF22D3EE),
    ),
    lightSemantic = BiyuyoSemanticColors(
        greenIncomeLight, coralExpenseLight, purpleTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        greenIncomeDark, coralExpenseDark, purpleTransferDark, amberAdjustDark, destructiveDark,
    ),
    mesh = listOf(Color(0xFF077995), Color(0xFF14B8A6), Color(0xFF6366F1)),
)

/**
 * After Wise: a very dark forest green carries the light theme (their button
 * and type color), and the signature bright lime takes over as `primary` in
 * dark — where the adaptive label renders near-black on it, exactly as Wise
 * does on their lime CTAs. Income moves to emerald so it cannot be mistaken
 * for the lime brand.
 */
private val wise = CatalogPalette(
    name = "Wise",
    lightColors = BiyuyoColors(
        background = Color(0xFFF4F6F0),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE9EEE2),
        surface3 = Color(0xFFDCE4D2),
        onSurface = Color(0xFF163300),
        onSurfaceVariant = Color(0xFF4A5D3A),
        onSurface3 = Color(0xFF7C8B6C),
        outline = Color(0xFFE2E9D9),
        outlineSoft = Color(0xFFEFF3E9),
        primary = Color(0xFF163300),
    ),
    // Neutral charcoal surfaces, NOT the olive-green ones a literal reading of
    // the brand suggests: tinting every dark surface green muddies the whole
    // screen and drags the lime accent down with it. Neutral ground lets the
    // lime actually pop, which is the point of the brand.
    darkColors = BiyuyoColors(
        background = Color(0xFF0C0E0B),
        surface = Color(0xFF141613),
        surfaceVariant = Color(0xFF1D201C),
        surface3 = Color(0xFF2A2E28),
        onSurface = Color(0xFFE8EAE5),
        onSurfaceVariant = Color(0xFFA8ADA3),
        onSurface3 = Color(0xFF787D74),
        outline = Color(0xFF2A2E28),
        outlineSoft = Color(0xFF1D201C),
        // A leaf green, NOT the signature lime. Wise uses that lime as a 10%
        // accent (a logo, one CTA); here `primary` fills buttons, chips,
        // toggle thumbs and every selected state, and a near-fluorescent tone
        // at that surface area is exhausting to look at.
        primary = Color(0xFF5CA84A),
    ),
    lightSemantic = BiyuyoSemanticColors(
        emeraldIncomeLight, coralExpenseLight, blueTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        emeraldIncomeDark, coralExpenseDark, blueTransferDark, amberAdjustDark, destructiveDark,
    ),
    mesh = listOf(Color(0xFF9FE870), Color(0xFF2AA3FF), Color(0xFFFF7759)),
)

/**
 * After Stripe: the "blurple" `#635BFF` over their pale blue-white canvas and
 * deep navy ink, with the rainbow gradient as the mesh. Transfer moves to teal
 * so it never reads as a washed-out version of the brand violet.
 */
private val stripe = CatalogPalette(
    name = "Stripe",
    lightColors = BiyuyoColors(
        background = Color(0xFFF6F9FC),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEDF2F7),
        surface3 = Color(0xFFDFE7F0),
        onSurface = Color(0xFF0A2540),
        onSurfaceVariant = Color(0xFF425466),
        onSurface3 = Color(0xFF8095AB),
        outline = Color(0xFFE3EAF2),
        outlineSoft = Color(0xFFF0F4F9),
        primary = Color(0xFF5E56FF),
    ),
    darkColors = BiyuyoColors(
        background = Color(0xFF071021),
        surface = Color(0xFF0F1B2E),
        surfaceVariant = Color(0xFF17263D),
        surface3 = Color(0xFF22344F),
        onSurface = Color(0xFFE6EDF7),
        onSurfaceVariant = Color(0xFFA3B4CC),
        onSurface3 = Color(0xFF6F8098),
        outline = Color(0xFF22344F),
        outlineSoft = Color(0xFF17263D),
        primary = Color(0xFF8B85FF),
    ),
    lightSemantic = BiyuyoSemanticColors(
        greenIncomeLight, coralExpenseLight, tealTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        greenIncomeDark, coralExpenseDark, tealTransferDark, amberAdjustDark, destructiveDark,
    ),
    mesh = listOf(Color(0xFF635BFF), Color(0xFF00D4FF), Color(0xFFFF80B5)),
)

/**
 * After Robinhood's refresh: monochrome base, acid "Robin Neon" as the accent,
 * and a true-black dark theme. Like Grafito the brand is hueless in light —
 * but here dark mode flips to full neon rather than staying quiet.
 */
private val robinhood = CatalogPalette(
    name = "Robinhood",
    lightColors = BiyuyoColors(
        background = Color(0xFFF7F7F5),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFEFEFED),
        surface3 = Color(0xFFE0E0DD),
        onSurface = Color(0xFF0A0A0A),
        onSurfaceVariant = Color(0xFF4B4B4B),
        onSurface3 = Color(0xFF7D7D7D),
        outline = Color(0xFFE5E5E2),
        outlineSoft = Color(0xFFF2F2F0),
        primary = Color(0xFF1A1A1A),
    ),
    darkColors = BiyuyoColors(
        // Off-black rather than #000000: pure black under an acid accent is
        // the harshest pairing there is, and OLED-true black also makes every
        // scroll edge shimmer.
        background = Color(0xFF0A0A0A),
        surface = Color(0xFF141414),
        surfaceVariant = Color(0xFF1F1F1F),
        surface3 = Color(0xFF2C2C2C),
        onSurface = Color(0xFFF5F5F5),
        onSurfaceVariant = Color(0xFFA3A3A3),
        onSurface3 = Color(0xFF737373),
        outline = Color(0xFF2C2C2C),
        outlineSoft = Color(0xFF1F1F1F),
        // Robin Neon tempered into a real green for the same reason as Wise's
        // lime: `#CCFF00` is a 10% brand accent, not a fill for every control.
        primary = Color(0xFF3FC463),
    ),
    lightSemantic = BiyuyoSemanticColors(
        greenIncomeLight, coralExpenseLight, blueTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        greenIncomeDark, coralExpenseDark, blueTransferDark, amberAdjustDark, destructiveDark,
    ),
    mesh = listOf(Color(0xFFCCFF00), Color(0xFF00C805), Color(0xFF6B7280)),
)

/**
 * After the Kanagawa colorscheme: Dragon for dark, Lotus for light. Unlike
 * every other candidate its semantic roles are the scheme's OWN hues — muted
 * sage, dusty rose, steel blue, wheat — rather than the shared money palette,
 * because that restraint is the whole character of the theme. Dragon already
 * cleared AA unchanged; only Lotus needed deepening.
 */
private val kanagawaLightSemantic = BiyuyoSemanticColors(
    income = SemanticColors(fg = Color(0xFF55693B), bg = Color(0xFFE2E4C6)),
    expense = SemanticColors(fg = Color(0xFFB13345), bg = Color(0xFFF3DAD9)),
    transfer = SemanticColors(fg = Color(0xFF486291), bg = Color(0xFFDAE0EC)),
    adjustment = SemanticColors(fg = Color(0xFF9E5400), bg = Color(0xFFF5E6C8)),
    destructive = SemanticColors(fg = Color(0xFFA03444), bg = null),
)

private val kanagawaDarkSemantic = BiyuyoSemanticColors(
    income = SemanticColors(fg = Color(0xFF87A987), bg = Color(0xFF1D251D)),
    expense = SemanticColors(fg = Color(0xFFC4746E), bg = Color(0xFF2A1C1B)),
    transfer = SemanticColors(fg = Color(0xFF8BA4B0), bg = Color(0xFF1B2429)),
    adjustment = SemanticColors(fg = Color(0xFFC4B28A), bg = Color(0xFF2A2418)),
    destructive = SemanticColors(fg = Color(0xFFE46876), bg = null),
)

private val kanagawa = CatalogPalette(
    name = "Kanagawa",
    lightColors = BiyuyoColors(
        background = Color(0xFFEFE8C8),
        surface = Color(0xFFF7F1D8),
        surfaceVariant = Color(0xFFE7DFB8),
        surface3 = Color(0xFFDED5A8),
        onSurface = Color(0xFF545464),
        onSurfaceVariant = Color(0xFF6C6284),
        onSurface3 = Color(0xFF8C86A0),
        outline = Color(0xFFDFD7AE),
        outlineSoft = Color(0xFFEAE3C2),
        primary = Color(0xFFA04A67),
    ),
    darkColors = BiyuyoColors(
        background = Color(0xFF0D0C0C),
        surface = Color(0xFF181616),
        surfaceVariant = Color(0xFF282727),
        surface3 = Color(0xFF393836),
        onSurface = Color(0xFFC5C9C5),
        onSurfaceVariant = Color(0xFFA6A69C),
        onSurface3 = Color(0xFF737C73),
        outline = Color(0xFF393836),
        outlineSoft = Color(0xFF282727),
        primary = Color(0xFFA292A3),
    ),
    lightSemantic = kanagawaLightSemantic,
    darkSemantic = kanagawaDarkSemantic,
    mesh = listOf(Color(0xFF8BA4B0), Color(0xFF87A987), Color(0xFFC4746E)),
)

/**
 * Pine green, periwinkle purple and a warm black as the three brand colors.
 *
 * The green is deliberately near-neutral (H167 S20) rather than a saturated
 * brand green, which is what lets it coexist with `income`: the money green is
 * yellower and far more saturated (H142 S72), a 24-degree hue and 52-point
 * saturation gap that reads as two different colors at chip size. A bluer
 * emerald income would sit 4 degrees away and re-create the collision.
 *
 * The purple is not decoration — it owns `transfer`, so it appears in real
 * controls (chips, badges, toggle thumbs) rather than only in the backdrop.
 * That is also why `adjustment` keeps its amber: with green and purple both
 * spoken for, the remaining roles need warm hues to stay separable.
 */
private val bosque = CatalogPalette(
    name = "Bosque",
    // Bosque is the SHIPPED theme, so this entry references the real tokens
    // instead of restating them. It used to hold its own copy of all ten
    // colors, which had already drifted: the copy's KDoc claimed the dark
    // primary measured 3.65:1 for shape and 5.44:1 for a white label, against
    // the token's 4.14:1 / 4.80:1. Recomputing `#4C7B71` over `#0B0909`
    // (luminance 0.168965 vs 0.002863) confirms the token is the correct one —
    // the copy carried stale numbers from an earlier iteration of the color.
    //
    // Every other entry below is still a literal, because those ARE
    // exploration candidates with no home in `:core:designsystem`.
    lightColors = lightBiyuyoColors,
    darkColors = darkBiyuyoColors,
    // Same reasoning as the colors above: these are the shipped semantics, not a
    // candidate set. The shared `greenIncomeLight`-style literals stay defined
    // because the other candidates below reuse them.
    lightSemantic = lightBiyuyoSemanticColors,
    darkSemantic = darkBiyuyoSemanticColors,
    // Duplicated from `:core:designsystem`'s `meshGreen`/`meshPeriwinkle`/
    // `meshDepth` because those are `internal` and this module cannot see them.
    // The three brand colors literally: pine, periwinkle, near-black. Both hue
    // stops are pushed past their token saturation on purpose — at the mesh's
    // 0.24/0.20 alphas the muted UI values wash out to grey over this canvas.
    mesh = listOf(Color(0xFF2E5F52), Color(0xFF7A6FD4), Color(0xFF1A1518)),
    // Inverted for the dark canvas: the same two hues LIFTED so they read
    // against near-black, and a purple-cast charcoal replacing the black stop,
    // which would otherwise be black on black. Keeping real luminance range
    // here also matters for the glass — a flat backdrop has nothing to refract.
    meshDark = listOf(Color(0xFF5F8C80), Color(0xFFA9ADEE), Color(0xFF3A3550)),
    // Set explicitly instead of falling through to `transfer.fg`. That default
    // is a TEXT color (`#B5B9F0`, luminance 0.508 — correct at 9.98:1 as type
    // on a dark surface), and in a dark theme a text color and a fill color
    // are opposite roles: type must be light, a fill must stay dark enough to
    // carry light type. Used as a fill it pushed `onColorFor` past its
    // crossover and stamped a near-black label on every accent control.
    // Same hue (H238), luminance 0.155: white label at 5.12:1.
    accentLight = Color(0xFF4A4C80),
    accentDark = Color(0xFF6265BC),
)

/**
 * The same three brand colors as [bosque] with the roles swapped: purple
 * becomes `primary` (buttons, chips, toggle thumbs, every selected state) and
 * the pine green drops into the SURFACES as a green-tinted black.
 *
 * This is the structural fix for the `primary`/`income` collision rather than
 * a tuned one — the two sit 95 degrees apart on the hue wheel, so no amount of
 * theme switching can make an action button read as a money-in indicator.
 *
 * Income deliberately stays green. Green/red is a learned OPPOSED pair; moving
 * money-in to purple while money-out keeps coral leaves two unrelated colors
 * with no opposition between them, which forces the reader back onto the sign.
 *
 * Transfer moves to teal because it is the only remaining hue with real
 * separation from the purple brand: blue lands 13 degrees away and violet 24,
 * both close enough to read as a washed-out primary at chip size.
 */
private val bosqueVioleta = CatalogPalette(
    name = "Bosque Violeta",
    lightColors = BiyuyoColors(
        background = Color(0xFFF1F4F2),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFE5EAE7),
        surface3 = Color(0xFFD5DBD8),
        onSurface = Color(0xFF0C110F),
        onSurfaceVariant = Color(0xFF4A524E),
        onSurface3 = Color(0xFF7E8783),
        outline = Color(0xFFDFE5E2),
        outlineSoft = Color(0xFFEDF1EF),
        primary = Color(0xFF4A4C80),
    ),
    darkColors = BiyuyoColors(
        // The pine green lives HERE now — a green-cast black rather than a
        // neutral one, so the third brand color is present on every screen
        // without competing with the purple for the eye.
        background = Color(0xFF0A0C0B),
        surface = Color(0xFF111413),
        surfaceVariant = Color(0xFF1A1E1C),
        surface3 = Color(0xFF272C2A),
        onSurface = Color(0xFFE7EDEA),
        onSurfaceVariant = Color(0xFFA1ABA6),
        onSurface3 = Color(0xFF737D78),
        outline = Color(0xFF272C2A),
        outlineSoft = Color(0xFF1A1E1C),
        // Lifted for the same reason as Bosque's sage: the light-theme purple
        // scores 1.9:1 against this background and would leave a floating
        // label. This clears 6.23:1 with a 5.92:1 adaptive label on top.
        primary = Color(0xFF898CC1),
    ),
    lightSemantic = BiyuyoSemanticColors(
        greenIncomeLight, coralExpenseLight, tealTransferLight, amberAdjustLight, destructiveLight,
    ),
    darkSemantic = BiyuyoSemanticColors(
        greenIncomeDark, coralExpenseDark, tealTransferDark, amberAdjustDark, destructiveDark,
    ),
    // Purple leads (it is the brand here) with the pine green as the second
    // stop, saturated up so it stays green instead of collapsing into the grey
    // it becomes at 0.20 alpha.
    mesh = listOf(Color(0xFF5A5CA0), Color(0xFF35735F), Color(0xFF12100F)),
    meshDark = listOf(Color(0xFF9EA1DB), Color(0xFF6E9A8F), Color(0xFF2A3040)),
    // Purple is `primary` here, so the accent slot carries the OTHER brand
    // color — the pine green — keeping both hues present on neutral controls.
    accentLight = Color(0xFF35735F),
    accentDark = Color(0xFF6E9A8F),
)

/**
 * Background treatments, orthogonal to the palette: the same colors read very
 * differently under a mesh, a flat fill, or a gradient — and how much contrast
 * the background carries also decides how much the glass has to refract.
 */
enum class BackgroundStyle(val label: String) {
    /** The design's three-stop radial mesh at its shipped alphas. */
    Mesh("Mesh"),

    /** No mesh at all — just the flat background token. The quietest option. */
    Plano("Plano"),

    /** A vertical wash from the background token into surfaceVariant. */
    Gradiente("Gradiente"),

    /** The mesh at roughly double alpha: the loudest, and the best for glass. */
    MeshIntenso("Mesh+"),

    /**
     * Procedural fractal noise — the only option not built from interpolation,
     * so it reads as material rather than as shapes. See
     * [com.myfinances.android.catalog.organicNoise].
     */
    Organico("Orgánico"),

    /**
     * The same field pushed harder. Kept as a comparison point rather than a
     * candidate: it is how you see WHERE the texture is, which the quiet
     * setting deliberately hides.
     */
    OrganicoIntenso("Orgánico+"),
}

val catalogPalettes: List<CatalogPalette> = listOf(
    // The two Bosque variants lead: they are the current direction, and putting
    // them side by side is the whole point of the green-vs-purple `primary`
    // comparison.
    bosque, bosqueVioleta,
    teal, medianoche, lima, violeta, grafito, wise, stripe, robinhood, kanagawa,
)
